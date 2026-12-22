package com.example.calls

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.util.Log
import com.example.data.CallSignalingRepository
import com.example.model.CallRoom
import com.example.model.CallStatus
import com.example.model.CallType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.Camera1Enumerator
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraVideoCapturer
import com.example.notifications.CallNotificationHelper
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoSource
import org.webrtc.VideoTrack

enum class CallPhase {
    IDLE,
    OUTGOING_RINGING,
    INCOMING_RINGING,
    CONNECTING,
    CONNECTED,
    ENDED,
    ERROR
}

data class ActiveCallUiState(
    val phase: CallPhase = CallPhase.IDLE,
    val roomId: String = "",
    val peerId: String = "",
    val peerName: String = "",
    val callType: CallType = CallType.VOICE,
    val isCaller: Boolean = false,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = true,
    val isVideoEnabled: Boolean = true,
    val elapsedSeconds: Long = 0L,
    val statusNote: String = ""
)

class WebRtcCallManager(
    context: Context,
    private val signalingRepo: CallSignalingRepository
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val eglBase: EglBase = EglBase.create()

    private var factory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null
    private var audioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null
    private var videoSource: VideoSource? = null
    private var localVideoTrack: VideoTrack? = null
    private var remoteVideoTrack: VideoTrack? = null
    private var videoCapturer: CameraVideoCapturer? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null

    private var localRenderer: SurfaceViewRenderer? = null
    private var remoteRenderer: SurfaceViewRenderer? = null

    private var roomObserverJob: Job? = null
    private var candidateObserverJob: Job? = null
    private var timerJob: Job? = null
    private val appliedCandidateIds = mutableSetOf<String>()
    private var remoteDescSet = false
    private val pendingIceCandidates = mutableListOf<IceCandidate>()
    private val pendingLocalIceCandidates = mutableListOf<IceCandidate>()
    private var previousAudioMode: Int = AudioManager.MODE_NORMAL

    private val _state = MutableStateFlow(ActiveCallUiState())
    val state: StateFlow<ActiveCallUiState> = _state.asStateFlow()

    private val iceServers = listOf(
        PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer()
    )

    private fun ensureFactory(): PeerConnectionFactory {
        factory?.let { return it }
        PeerConnectionFactory.initialize(
            PeerConnectionFactory.InitializationOptions.builder(appContext)
                .setEnableInternalTracer(false)
                .createInitializationOptions()
        )
        val created = PeerConnectionFactory.builder()
            .setVideoEncoderFactory(DefaultVideoEncoderFactory(eglBase.eglBaseContext, true, true))
            .setVideoDecoderFactory(DefaultVideoDecoderFactory(eglBase.eglBaseContext))
            .createPeerConnectionFactory()
        factory = created
        return created
    }

    fun attachLocalRenderer(renderer: SurfaceViewRenderer?) {
        if (localRenderer === renderer) return
        localRenderer?.let { prev -> localVideoTrack?.removeSink(prev) }
        localRenderer = renderer
        if (renderer != null) {
            localVideoTrack?.addSink(renderer)
        }
    }

    fun attachRemoteRenderer(renderer: SurfaceViewRenderer?) {
        if (remoteRenderer === renderer) return
        remoteRenderer?.let { prev -> remoteVideoTrack?.removeSink(prev) }
        remoteRenderer = renderer
        if (renderer != null) {
            remoteVideoTrack?.addSink(renderer)
        }
    }

    fun presentIncomingCall(room: CallRoom) {
        val current = _state.value
        if (current.phase != CallPhase.IDLE) return
        _state.value = ActiveCallUiState(
            phase = CallPhase.INCOMING_RINGING,
            roomId = room.id,
            peerId = room.callerId,
            peerName = room.callerName.ifBlank { "Citizen" },
            callType = CallType.fromRaw(room.callType),
            isCaller = false,
            isSpeakerOn = CallType.fromRaw(room.callType) == CallType.VIDEO,
            isVideoEnabled = CallType.fromRaw(room.callType) == CallType.VIDEO
        )
    }

    fun dismissIncomingIfIdle(roomId: String) {
        val current = _state.value
        if (current.phase == CallPhase.INCOMING_RINGING && current.roomId == roomId) {
            _state.value = ActiveCallUiState()
        }
    }

    fun startOutgoingCall(
        callerName: String,
        calleeId: String,
        calleeName: String,
        callType: CallType,
        callerApp: String = "CITIZEN"
    ) {
        CallNotificationHelper.cancelIncomingCallNotification(appContext)
        cleanupSession(updateStatus = false)
        val isVideo = callType == CallType.VIDEO
        _state.value = ActiveCallUiState(
            phase = CallPhase.OUTGOING_RINGING,
            peerId = calleeId,
            peerName = calleeName,
            callType = callType,
            isCaller = true,
            isSpeakerOn = isVideo,
            isVideoEnabled = isVideo
        )
        configureAudioForCall(speaker = isVideo)

        val pcFactory = try {
            ensureFactory()
        } catch (e: Exception) {
            Log.e(TAG, "WebRTC init failed", e)
            _state.update { it.copy(phase = CallPhase.ERROR, statusNote = e.message.orEmpty()) }
            return
        }

        val pc = createPeerConnection(pcFactory, isCaller = true)
        if (pc == null) {
            _state.update { it.copy(phase = CallPhase.ERROR, statusNote = "PeerConnection unavailable") }
            return
        }
        peerConnection = pc
        addLocalTracks(pcFactory, pc, isVideo)

        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", if (isVideo) "true" else "false"))
        }

        pc.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(sdp: SessionDescription?) {
                if (sdp == null) return
                pc.setLocalDescription(object : SimpleSdpObserver() {
                    override fun onSetSuccess() {
                        scope.launch {
                            val res = signalingRepo.createCallRoom(
                                callerName = callerName,
                                calleeId = calleeId,
                                calleeName = calleeName,
                                callType = callType,
                                callerApp = callerApp,
                                offerSdp = sdp.description,
                                offerType = sdp.type.canonicalForm()
                            )
                            res.onSuccess { roomId ->
                                _state.update { it.copy(roomId = roomId) }
                                flushLocalIceCandidates(roomId, isCaller = true)
                                observeRoom(roomId, isCaller = true)
                                observeCandidates(roomId, listenToCaller = false)
                            }.onFailure { err ->
                                Log.e(TAG, "createCallRoom failed", err)
                                _state.update { it.copy(phase = CallPhase.ERROR, statusNote = err.message.orEmpty()) }
                            }
                        }
                    }

                    override fun onSetFailure(error: String?) {
                        Log.e(TAG, "setLocalDescription offer failed: $error")
                        _state.update { it.copy(phase = CallPhase.ERROR, statusNote = error.orEmpty()) }
                    }
                }, sdp)
            }

            override fun onCreateFailure(error: String?) {
                Log.e(TAG, "createOffer failed: $error")
                _state.update { it.copy(phase = CallPhase.ERROR, statusNote = error.orEmpty()) }
            }
        }, constraints)
    }

    fun acceptIncomingCall(room: CallRoom) {
        CallNotificationHelper.cancelIncomingCallNotification(appContext)
        val isVideo = CallType.fromRaw(room.callType) == CallType.VIDEO
        cleanupSession(updateStatus = false)
        _state.value = ActiveCallUiState(
            phase = CallPhase.CONNECTING,
            roomId = room.id,
            peerId = room.callerId,
            peerName = room.callerName.ifBlank { "Citizen" },
            callType = CallType.fromRaw(room.callType),
            isCaller = false,
            isSpeakerOn = isVideo,
            isVideoEnabled = isVideo
        )
        configureAudioForCall(speaker = isVideo)

        val pcFactory = try {
            ensureFactory()
        } catch (e: Exception) {
            Log.e(TAG, "WebRTC init failed", e)
            _state.update { it.copy(phase = CallPhase.ERROR, statusNote = e.message.orEmpty()) }
            return
        }

        val pc = createPeerConnection(pcFactory, isCaller = false)
        if (pc == null) {
            _state.update { it.copy(phase = CallPhase.ERROR, statusNote = "PeerConnection unavailable") }
            return
        }
        peerConnection = pc
        addLocalTracks(pcFactory, pc, isVideo)

        observeRoom(room.id, isCaller = false)
        observeCandidates(room.id, listenToCaller = true)

        scope.launch {
            val freshRoom = if (room.offerSdp.isBlank()) signalingRepo.getCallRoom(room.id) ?: room else room
            if (freshRoom.offerSdp.isBlank()) {
                _state.update { it.copy(phase = CallPhase.ERROR, statusNote = "Missing call offer") }
                return@launch
            }
            val offerDesc = SessionDescription(SessionDescription.Type.OFFER, freshRoom.offerSdp)
            pc.setRemoteDescription(object : SimpleSdpObserver() {
                override fun onSetSuccess() {
                    remoteDescSet = true
                    drainPendingIceCandidates()
                    val constraints = MediaConstraints().apply {
                        mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
                        mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", if (isVideo) "true" else "false"))
                    }
                    pc.createAnswer(object : SimpleSdpObserver() {
                        override fun onCreateSuccess(answerSdp: SessionDescription?) {
                            if (answerSdp == null) return
                            pc.setLocalDescription(object : SimpleSdpObserver() {
                                override fun onSetSuccess() {
                                    scope.launch {
                                        signalingRepo.setAnswer(
                                            roomId = freshRoom.id,
                                            answerSdp = answerSdp.description,
                                            answerType = answerSdp.type.canonicalForm()
                                        )
                                        flushLocalIceCandidates(freshRoom.id, isCaller = false)
                                    }
                                }

                                override fun onSetFailure(error: String?) {
                                    Log.e(TAG, "setLocalDescription answer failed: $error")
                                    _state.update { it.copy(phase = CallPhase.ERROR, statusNote = error.orEmpty()) }
                                }
                            }, answerSdp)
                        }

                        override fun onCreateFailure(error: String?) {
                            Log.e(TAG, "createAnswer failed: $error")
                            _state.update { it.copy(phase = CallPhase.ERROR, statusNote = error.orEmpty()) }
                        }
                    }, constraints)
                }

                override fun onSetFailure(error: String?) {
                    Log.e(TAG, "setRemoteDescription offer failed: $error")
                    _state.update { it.copy(phase = CallPhase.ERROR, statusNote = error.orEmpty()) }
                }
            }, offerDesc)
        }
    }

    fun rejectIncomingCall(roomId: String) {
        CallNotificationHelper.cancelIncomingCallNotification(appContext)
        scope.launch {
            signalingRepo.updateCallStatus(roomId, CallStatus.REJECTED)
        }
        cleanupSession(updateStatus = false)
        _state.value = ActiveCallUiState()
    }

    fun endCall() {
        val roomId = _state.value.roomId
        val finalStatus = if (_state.value.phase == CallPhase.OUTGOING_RINGING || _state.value.phase == CallPhase.CONNECTED || _state.value.phase == CallPhase.CONNECTING) {
            CallStatus.ENDED
        } else {
            CallStatus.ENDED
        }
        if (roomId.isNotBlank()) {
            scope.launch { signalingRepo.updateCallStatus(roomId, finalStatus) }
        }
        cleanupSession(updateStatus = false)
        _state.value = ActiveCallUiState()
    }

    fun toggleMute() {
        val next = !_state.value.isMuted
        localAudioTrack?.setEnabled(!next)
        _state.update { it.copy(isMuted = next) }
    }

    fun toggleSpeaker() {
        val next = !_state.value.isSpeakerOn
        applySpeakerRoute(next)
        _state.update { it.copy(isSpeakerOn = next) }
    }

    fun toggleVideo() {
        val next = !_state.value.isVideoEnabled
        localVideoTrack?.setEnabled(next)
        _state.update { it.copy(isVideoEnabled = next) }
    }

    fun switchCamera() {
        videoCapturer?.switchCamera(null)
    }

    private fun createPeerConnection(
        pcFactory: PeerConnectionFactory,
        isCaller: Boolean
    ): PeerConnection? {
        val config = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        }
        return pcFactory.createPeerConnection(config, object : PeerConnection.Observer {
            override fun onSignalingChange(state: PeerConnection.SignalingState?) = Unit
            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
                scope.launch {
                    when (state) {
                        PeerConnection.IceConnectionState.CONNECTED,
                        PeerConnection.IceConnectionState.COMPLETED -> {
                            _state.update { it.copy(phase = CallPhase.CONNECTED) }
                            startTimerIfNeeded()
                        }
                        PeerConnection.IceConnectionState.DISCONNECTED,
                        PeerConnection.IceConnectionState.FAILED,
                        PeerConnection.IceConnectionState.CLOSED -> {
                            if (_state.value.phase == CallPhase.CONNECTED) {
                                endCall()
                            }
                        }
                        else -> Unit
                    }
                }
            }
            override fun onIceConnectionReceivingChange(receiving: Boolean) = Unit
            override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) = Unit
            override fun onIceCandidate(candidate: IceCandidate?) {
                if (candidate == null) return
                val roomId = _state.value.roomId
                if (roomId.isNotBlank()) {
                    scope.launch {
                        signalingRepo.addIceCandidate(
                            roomId = roomId,
                            isCaller = isCaller,
                            sdpMid = candidate.sdpMid.orEmpty(),
                            sdpMLineIndex = candidate.sdpMLineIndex,
                            candidate = candidate.sdp
                        )
                    }
                } else {
                    synchronized(pendingLocalIceCandidates) {
                        pendingLocalIceCandidates.add(candidate)
                    }
                }
            }
            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) = Unit
            override fun onAddStream(stream: MediaStream?) = Unit
            override fun onRemoveStream(stream: MediaStream?) = Unit
            override fun onDataChannel(channel: DataChannel?) = Unit
            override fun onRenegotiationNeeded() = Unit
            override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {
                val track = receiver?.track()
                if (track is VideoTrack) {
                    scope.launch {
                        remoteVideoTrack = track
                        remoteRenderer?.let { track.addSink(it) }
                    }
                }
            }
        })
    }

    private fun addLocalTracks(
        pcFactory: PeerConnectionFactory,
        pc: PeerConnection,
        includeVideo: Boolean
    ) {
        val audioConstraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
        }
        val aSource = pcFactory.createAudioSource(audioConstraints)
        val aTrack = pcFactory.createAudioTrack("ARDAMSa0", aSource)
        aTrack.setEnabled(true)
        audioSource = aSource
        localAudioTrack = aTrack
        pc.addTrack(aTrack, listOf("ARDAMS"))

        if (includeVideo) {
            val capturer = createCameraCapturer()
            if (capturer != null) {
                val helper = SurfaceTextureHelper.create("WebRtcCaptureThread", eglBase.eglBaseContext)
                val vSource = pcFactory.createVideoSource(capturer.isScreencast)
                capturer.initialize(helper, appContext, vSource.capturerObserver)
                runCatching { capturer.startCapture(640, 480, 24) }
                val vTrack = pcFactory.createVideoTrack("ARDAMSv0", vSource)
                vTrack.setEnabled(true)
                localRenderer?.let { vTrack.addSink(it) }
                videoCapturer = capturer
                surfaceTextureHelper = helper
                videoSource = vSource
                localVideoTrack = vTrack
                pc.addTrack(vTrack, listOf("ARDAMS"))
            }
        }
    }

    private fun createCameraCapturer(): CameraVideoCapturer? {
        runCatching {
            val enum2 = Camera2Enumerator(appContext)
            val names2 = enum2.deviceNames
            val front2 = names2.firstOrNull { enum2.isFrontFacing(it) }
            if (front2 != null) enum2.createCapturer(front2, null)?.let { return it }
            val back2 = names2.firstOrNull { enum2.isBackFacing(it) }
            if (back2 != null) enum2.createCapturer(back2, null)?.let { return it }
        }
        return runCatching {
            val enum1 = Camera1Enumerator(false)
            val names1 = enum1.deviceNames
            val front1 = names1.firstOrNull { enum1.isFrontFacing(it) }
            if (front1 != null) enum1.createCapturer(front1, null)?.let { return it }
            val back1 = names1.firstOrNull { enum1.isBackFacing(it) }
            back1?.let { enum1.createCapturer(it, null) }
        }.getOrNull()
    }

    private fun flushLocalIceCandidates(roomId: String, isCaller: Boolean) {
        val buffered = synchronized(pendingLocalIceCandidates) {
            val copy = pendingLocalIceCandidates.toList()
            pendingLocalIceCandidates.clear()
            copy
        }
        buffered.forEach { candidate ->
            scope.launch {
                signalingRepo.addIceCandidate(
                    roomId = roomId,
                    isCaller = isCaller,
                    sdpMid = candidate.sdpMid.orEmpty(),
                    sdpMLineIndex = candidate.sdpMLineIndex,
                    candidate = candidate.sdp
                )
            }
        }
    }

    private fun observeRoom(roomId: String, isCaller: Boolean) {
        roomObserverJob?.cancel()
        roomObserverJob = scope.launch {
            signalingRepo.observeCallRoom(roomId).collect { room ->
                if (room == null) return@collect
                val status = CallStatus.fromRaw(room.status)
                if (status == CallStatus.REJECTED || status == CallStatus.ENDED) {
                    cleanupSession(updateStatus = false)
                    _state.value = ActiveCallUiState()
                    return@collect
                }
                if (isCaller && status == CallStatus.ACCEPTED && room.answerSdp.isNotBlank() && !remoteDescSet) {
                    val pc = peerConnection ?: return@collect
                    val answer = SessionDescription(SessionDescription.Type.ANSWER, room.answerSdp)
                    pc.setRemoteDescription(object : SimpleSdpObserver() {
                        override fun onSetSuccess() {
                            remoteDescSet = true
                            drainPendingIceCandidates()
                            _state.update { it.copy(phase = CallPhase.CONNECTING) }
                        }
                    }, answer)
                }
            }
        }
    }

    private fun observeCandidates(roomId: String, listenToCaller: Boolean) {
        candidateObserverJob?.cancel()
        candidateObserverJob = scope.launch {
            signalingRepo.observeRemoteCandidates(roomId, listenToCaller).collect { list ->
                list.forEach { data ->
                    if (data.id.isNotBlank() && appliedCandidateIds.add(data.id)) {
                        val ice = IceCandidate(data.sdpMid, data.sdpMLineIndex, data.candidate)
                        if (remoteDescSet) {
                            peerConnection?.addIceCandidate(ice)
                        } else {
                            pendingIceCandidates.add(ice)
                        }
                    }
                }
            }
        }
    }

    private fun drainPendingIceCandidates() {
        val pc = peerConnection ?: return
        pendingIceCandidates.forEach { pc.addIceCandidate(it) }
        pendingIceCandidates.clear()
    }

    private fun startTimerIfNeeded() {
        if (timerJob?.isActive == true) return
        timerJob = scope.launch {
            while (true) {
                delay(1000L)
                _state.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1L) }
            }
        }
    }

    private fun configureAudioForCall(speaker: Boolean) {
        runCatching {
            previousAudioMode = audioManager.mode
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            applySpeakerRoute(speaker)
        }
    }

    private fun applySpeakerRoute(speaker: Boolean) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (speaker) {
                    val spk = audioManager.availableCommunicationDevices
                        .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                    if (spk != null) audioManager.setCommunicationDevice(spk)
                } else {
                    val earpiece = audioManager.availableCommunicationDevices
                        .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE }
                    if (earpiece != null) audioManager.setCommunicationDevice(earpiece)
                    else audioManager.clearCommunicationDevice()
                }
            } else {
                @Suppress("DEPRECATION")
                audioManager.isSpeakerphoneOn = speaker
            }
        }
    }

    private fun cleanupSession(updateStatus: Boolean) {
        if (updateStatus) {
            val roomId = _state.value.roomId
            if (roomId.isNotBlank()) {
                scope.launch { signalingRepo.updateCallStatus(roomId, CallStatus.ENDED) }
            }
        }
        timerJob?.cancel()
        timerJob = null
        roomObserverJob?.cancel()
        roomObserverJob = null
        candidateObserverJob?.cancel()
        candidateObserverJob = null
        CallNotificationHelper.cancelIncomingCallNotification(appContext)
        appliedCandidateIds.clear()
        pendingIceCandidates.clear()
        synchronized(pendingLocalIceCandidates) { pendingLocalIceCandidates.clear() }
        remoteDescSet = false

        runCatching { videoCapturer?.stopCapture() }
        runCatching { videoCapturer?.dispose() }
        videoCapturer = null
        runCatching { surfaceTextureHelper?.dispose() }
        surfaceTextureHelper = null

        localRenderer?.let { prev -> localVideoTrack?.removeSink(prev) }
        remoteRenderer?.let { prev -> remoteVideoTrack?.removeSink(prev) }
        localVideoTrack?.dispose()
        localVideoTrack = null
        remoteVideoTrack = null
        videoSource?.dispose()
        videoSource = null
        localAudioTrack?.dispose()
        localAudioTrack = null
        audioSource?.dispose()
        audioSource = null
        peerConnection?.close()
        peerConnection?.dispose()
        peerConnection = null

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audioManager.clearCommunicationDevice()
            } else {
                @Suppress("DEPRECATION")
                audioManager.isSpeakerphoneOn = false
            }
            audioManager.mode = previousAudioMode
        }
    }

    fun release() {
        cleanupSession(updateStatus = false)
        runCatching { factory?.dispose() }
        factory = null
        runCatching { eglBase.release() }
        scope.cancel()
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(sdp: SessionDescription?) = Unit
        override fun onSetSuccess() = Unit
        override fun onCreateFailure(error: String?) = Unit
        override fun onSetFailure(error: String?) = Unit
    }

    companion object {
        private const val TAG = "WebRtcCallManager"
    }
}
