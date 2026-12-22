package com.example.model

enum class WikiCategory(val id: String) {
    ALL("all"),
    CIRCULAR_ECONOMY("circular"),
    UN_SDGS("sdgs"),
    GLOBAL_CONVENTIONS("conventions"),
    INDIA_RULES("india_rules"),
    BOOKMARKS("bookmarks")
}

data class WikiText(
    val en: String,
    val ta: String,
    val hi: String
) {
    fun get(langCode: String): String = when (langCode) {
        "ta" -> ta
        "hi" -> hi
        else -> en
    }
}

data class WikiQuizQuestion(
    val prompt: WikiText,
    val options: List<WikiText>,
    val correctIndex: Int
)

data class WikiArticle(
    val id: String,
    val category: WikiCategory,
    val badge: WikiText,
    val title: WikiText,
    val summary: WikiText,
    val sections: List<WikiText>,
    val keyTakeaway: WikiText,
    val citizenDuty: WikiText,
    val penaltyNote: WikiText,
    val isLegalRule: Boolean = false,
    val searchKeywords: String = "",
    val highlightStreams: Boolean = false,
    val quiz: List<WikiQuizQuestion> = emptyList()
)

object SwachhWikiCatalog {

    val allArticles: List<WikiArticle> = listOf(
        // ==================== CIRCULAR ECONOMY ====================
        WikiArticle(
            id = "circular_7r",
            category = WikiCategory.CIRCULAR_ECONOMY,
            badge = WikiText("Circular Economy • 7R", "வட்டப் பொருளாதாரம் • 7R", "चक्रीय अर्थव्यवस्था • 7R"),
            title = WikiText(
                "Linear vs Circular Economy & 7R Framework",
                "நேரியல் எதிர் வட்டப் பொருளாதாரம் மற்றும் 7R கட்டமைப்பு",
                "रेखीय बनाम चक्रीय अर्थव्यवस्था और 7R ढाँचा"
            ),
            summary = WikiText(
                "A linear economy takes resources, makes products, and dumps them as waste. A circular economy keeps materials in continuous use through design, repair, reuse, and recycling.",
                "நேரியல் பொருளாதாரம் வளங்களை எடுத்துப் பொருட்களைச் செய்து குப்பையாக வீசுகிறது. வட்டப் பொருளாதாரம் வடிவமைப்பு, பழுதுபார்ப்பு, மறுபயன்பாடு மற்றும் மறுசுழற்சி மூலம் பொருட்களைத் தொடர்ந்து பயன்பாட்டில் வைக்கிறது.",
                "रेखीय अर्थव्यवस्था संसाधन लेकर उत्पाद बनाती है और उन्हें कचरे के रूप में फेंक देती है। चक्रीय अर्थव्यवस्था डिज़ाइन, मरम्मत, पुनः उपयोग और पुनर्चक्रण के ज़रिए सामग्री को लगातार उपयोग में रखती है।"
            ),
            sections = listOf(
                WikiText(
                    "Refuse & Rethink: Say no to single-use plastics and unnecessary packaging before waste is ever created.",
                    "மறுக்கவும் மற்றும் மறுபரிசீலிக்கவும்: குப்பை உருவாகும் முன்பே ஒருமுறை பயன்படுத்தும் நெகிழி மற்றும் தேவையற்ற பொதிகளைத் தவிர்க்கவும்.",
                    "मना करें और पुनर्विचार करें: कचरा पैदा होने से पहले ही सिंगल-यूज़ प्लास्टिक और अनावश्यक पैकेजिंग को न कहें।"
                ),
                WikiText(
                    "Reduce & Reuse: Choose durable bottles, cloth bags, and refill containers instead of disposable items.",
                    "குறைக்கவும் மற்றும் மீண்டும் பயன்படுத்தவும்: ஒருமுறை வீசும் பொருட்களுக்குப் பதிலாக நீடித்த பாட்டில்கள், துணிப் பைகள் மற்றும் நிரப்பும் கலன்களைத் தேர்ந்தெடுக்கவும்.",
                    "कम करें और पुनः उपयोग करें: डिस्पोज़ेबल सामान की जगह टिकाऊ बोतलें, कपड़े के थैले और दोबारा भरने वाले डिब्बे चुनें।"
                ),
                WikiText(
                    "Repair, Refurbish & Recycle: Fix broken electronics, donate usable goods, and hand over clean dry waste for recycling.",
                    "பழுதுபார்க்கவும், புதுப்பிக்கவும் மற்றும் மறுசுழற்சி செய்யவும்: பழுதான மின்சாதனங்களைச் சரிசெய்யவும், பயனுள்ள பொருட்களைத் தானம் செய்யவும், சுத்தமான உலர் கழிவுகளை மறுசுழற்சிக்கு வழங்கவும்.",
                    "मरम्मत, नवीनीकरण और पुनर्चक्रण: खराब उपकरण ठीक कराएँ, काम का सामान दान करें और साफ़ सूखा कचरा पुनर्चक्रण के लिए दें।"
                )
            ),
            keyTakeaway = WikiText(
                "Recycling is the last step—refusing, reducing, reusing, and repairing save far more energy and money.",
                "மறுசுழற்சி கடைசி படி மட்டுமே — தவிர்த்தல், குறைத்தல், மறுபயன்பாடு மற்றும் பழுதுபார்ப்பு அதிக ஆற்றலையும் பணத்தையும் சேமிக்கின்றன.",
                "पुनर्चक्रण अंतिम कदम है — मना करना, कम करना, पुनः उपयोग और मरम्मत कहीं अधिक ऊर्जा और पैसा बचाते हैं।"
            ),
            citizenDuty = WikiText(
                "Carry a cloth bag daily, separate wet and dry waste at source, and repair appliances before replacing them.",
                "தினமும் துணிப் பையை எடுத்துச் செல்லுங்கள், ஈர மற்றும் உலர் குப்பைகளை வீட்டிலேயே பிரியுங்கள், பொருட்களை மாற்றுமுன் பழுதுபார்க்கவும்.",
                "रोज़ कपड़े का थैला साथ रखें, गीला और सूखा कचरा घर पर ही अलग करें और नया खरीदने से पहले मरम्मत कराएँ।"
            ),
            penaltyNote = WikiText(
                "Single-use plastic bags and cutlery banned under national plastic rules attract municipal spot fines.",
                "தேசிய நெகிழி விதிகளின்படி தடைசெய்யப்பட்ட ஒருமுறை பயன்படுத்தும் பைகள் மற்றும் பொருட்களுக்கு உள்ளாட்சி அபராதம் விதிக்கப்படும்.",
                "राष्ट्रीय प्लास्टिक नियमों के तहत प्रतिबंधित सिंगल-यूज़ प्लास्टिक पर स्थानीय निकाय जुर्माना लगा सकते हैं।"
            ),
            searchKeywords = "circular economy linear 7r refuse rethink reduce reuse repair refurbish recycle",
            quiz = listOf(
                WikiQuizQuestion(
                    prompt = WikiText(
                        "Which model keeps products and materials in continuous use?",
                        "எந்த முறை பொருட்களைத் தொடர்ந்து பயன்பாட்டில் வைக்கிறது?",
                        "कौन-सा मॉडल उत्पादों और सामग्री को लगातार उपयोग में रखता है?"
                    ),
                    options = listOf(
                        WikiText("Linear take-make-dispose", "நேரியல் எடு-செய்-வீசு முறை", "रेखीय लो-बनाओ-फेंको"),
                        WikiText("Circular economy", "வட்டப் பொருளாதாரம்", "चक्रीय अर्थव्यवस्था"),
                        WikiText("Open dumping", "திறந்தவெளி குப்பை கொட்டுதல்", "खुला कचरा डंपिंग")
                    ),
                    correctIndex = 1
                ),
                WikiQuizQuestion(
                    prompt = WikiText(
                        "What should come first in the 7R framework?",
                        "7R கட்டமைப்பில் முதலில் வர வேண்டியது எது?",
                        "7R ढाँचे में सबसे पहले क्या आना चाहिए?"
                    ),
                    options = listOf(
                        WikiText("Recycle", "மறுசுழற்சி", "पुनर्चक्रण"),
                        WikiText("Refuse & Rethink", "மறுக்கவும் மற்றும் மறுபரிசீலிக்கவும்", "मना करें और पुनर्विचार करें"),
                        WikiText("Landfill", "குப்பைக் கிடங்கு", "लैंडफिल")
                    ),
                    correctIndex = 1
                ),
                WikiQuizQuestion(
                    prompt = WikiText(
                        "Why is repairing electronics helpful?",
                        "மின்னணுப் பொருட்களைப் பழுதுபார்ப்பது ஏன் பயனுள்ளது?",
                        "इलेक्ट्रॉनिक सामान की मरम्मत क्यों उपयोगी है?"
                    ),
                    options = listOf(
                        WikiText("Extends product life and cuts e-waste", "ஆயுளை நீட்டித்து மின்-கழிவைக் குறைக்கும்", "उत्पाद की आयु बढ़ाकर ई-कचरा घटाती है"),
                        WikiText("Increases toxic landfill waste", "நச்சுக் கழிவுகளை அதிகரிக்கும்", "ज़हरीला कचरा बढ़ाती है"),
                        WikiText("Blocks recycling", "மறுசுழற்சியைத் தடுக்கும்", "पुनर्चक्रण रोकती है")
                    ),
                    correctIndex = 0
                )
            )
        ),
        WikiArticle(
            id = "circular_facilities",
            category = WikiCategory.CIRCULAR_ECONOMY,
            badge = WikiText("Processing Tech", "செயலாக்க நுட்பம்", "प्रसंस्करण तकनीक"),
            title = WikiText(
                "MRF, Bio-Methanation & RDF",
                "பொருள் மீட்பு மையம், உயிர்-மீத்தேன் மற்றும் ஆற்றல் எரிபொருள்",
                "एमआरएफ, बायो-मिथेनेशन और आरडीएफ"
            ),
            summary = WikiText(
                "Modern cities turn segregated waste into resources using Material Recovery Facilities, bio-methanation plants, and Refuse-Derived Fuel for cement kilns.",
                "நவீன நகரங்கள் பிரிக்கப்பட்ட குப்பைகளைப் பொருள் மீட்பு மையங்கள், உயிர்-மீத்தேன் ஆலைகள் மற்றும் சிமென்ட் ஆலைகளுக்கான எரிபொருளாக மாற்றுகின்றன.",
                "आधुनिक शहर अलग किए गए कचरे को सामग्री पुनर्प्राप्ति केंद्र, बायो-मिथेनेशन प्लांट और सीमेंट उद्योग के ईंधन में बदलते हैं।"
            ),
            sections = listOf(
                WikiText(
                    "Material Recovery Facility (MRF): Sorts clean dry waste like paper, plastic, metal, and glass into high-value recyclable bales.",
                    "பொருள் மீட்பு மையம்: காகிதம், நெகிழி, உலோகம் மற்றும் கண்ணாடி போன்ற உலர் கழிவுகளை மதிப்புமிக்க மறுசுழற்சிப் பொதிகளாகப் பிரிக்கிறது.",
                    "सामग्री पुनर्प्राप्ति केंद्र: कागज़, प्लास्टिक, धातु और काँच जैसे सूखे कचरे को छाँटकर पुनर्चक्रण योग्य बंडलों में बदलता है।"
                ),
                WikiText(
                    "Bio-Methanation: Converts wet organic waste without oxygen into clean cooking gas or electricity plus nutrient-rich slurry.",
                    "உயிர்-மீத்தேன் உற்பத்தி: ஈரக் கழிவை ஆக்சிஜன் இல்லாமல் சிதைத்து சமையல் எரிவாயு அல்லது மின்சாரம் மற்றும் சத்தான உரக் கரைசலாக மாற்றுகிறது.",
                    "बायो-मिथेनेशन: गीले जैविक कचरे को बिना ऑक्सीजन के स्वच्छ बायोगैस या बिजली और पोषक घोल में बदलता है।"
                ),
                WikiText(
                    "Refuse-Derived Fuel (RDF): High-energy non-recyclable dry fractions shredded and co-processed in cement kilns instead of coal.",
                    "கழிவு எரிபொருள்: மறுசுழற்சி செய்ய இயலாத உலர் கழிவுகளைத் தூளாக்கி நிலக்கரிக்குப் பதிலாக சிமென்ட் ஆலைகளில் எரிபொருளாகப் பயன்படுத்துகின்றனர்.",
                    "अपशिष्ट व्युत्पन्न ईंधन: गैर-पुनर्चक्रण योग्य सूखे कचरे को टुकड़ों में बदलकर कोयले की जगह सीमेंट भट्टियों में जलाया जाता है।"
                )
            ),
            keyTakeaway = WikiText(
                "Mixed waste clogs sorting machines and ruins compost—clean source segregation powers every city plant.",
                "கலந்த குப்பை இயந்திரங்களை அடைத்து உரத்தின் தரத்தைக் கெடுக்கும் — வீட்டிலேயே பிரிப்பது அனைத்து ஆலைகளுக்கும் அடிப்படையாகும்.",
                "मिश्रित कचरा मशीनों को जाम कर देता है और खाद खराब करता है — स्रोत पर अलगाव हर प्लांट की नींव है।"
            ),
            citizenDuty = WikiText(
                "Keep food scraps strictly separate from foil packets, paper, and glass before handing over to collection vans.",
                "சேகரிப்பு வண்டியில் கொடுக்குமுன் உணவுக் கழிவை நெகிழி, காகிதம் மற்றும் கண்ணாடியிலிருந்து முற்றிலும் தனியாக வையுங்கள்.",
                "कचरा गाड़ी में देने से पहले खाने के कचरे को पैकेट, कागज़ और काँच से बिल्कुल अलग रखें।"
            ),
            penaltyNote = WikiText(
                "Dumping mixed waste breaks municipal processing rules and may cause collection refusal or user fines.",
                "கலந்த குப்பையைக் கொட்டுவது நகராட்சி விதிகளை மீறுவதாகும்; சேகரிப்பு மறுக்கப்படலாம் அல்லது அபராதம் விதிக்கப்படலாம்.",
                "मिश्रित कचरा देना नगर निगम नियमों का उल्लंघन है और इससे संग्रह रुक सकता है या जुर्माना लग सकता है।"
            ),
            searchKeywords = "mrf bio-methanation biomethanation rdf cement kiln biogas composting circular",
            quiz = listOf(
                WikiQuizQuestion(
                    prompt = WikiText(
                        "What does a bio-methanation plant produce from wet waste?",
                        "உயிர்-மீத்தேன் ஆலை ஈரக் கழிவிலிருந்து எதை உருவாக்குகிறது?",
                        "बायो-मिथेनेशन प्लांट गीले कचरे से क्या बनाता है?"
                    ),
                    options = listOf(
                        WikiText("Biogas/electricity and nutrient slurry", "உயிர்-எரிவாயு / மின்சாரம் மற்றும் உரக் கரைசல்", "बायोगैस/बिजली और पोषक घोल"),
                        WikiText("Plastic pellets", "நெகிழித் துகள்கள்", "प्लास्टिक के दाने"),
                        WikiText("Electronic chips", "மின்னணுச் சில்லுகள்", "इलेक्ट्रॉनिक चिप्स")
                    ),
                    correctIndex = 0
                ),
                WikiQuizQuestion(
                    prompt = WikiText(
                        "What is RDF mainly used to replace in cement kilns?",
                        "சிமென்ட் ஆலைகளில் எதற்குப் பதிலாகக் கழிவு எரிபொருள் பயன்படுத்தப்படுகிறது?",
                        "सीमेंट भट्टियों में किसकी जगह आरडीएफ का उपयोग होता है?"
                    ),
                    options = listOf(
                        WikiText("Water", "தண்ணீர்", "पानी"),
                        WikiText("Coal", "நிலக்கரி", "कोयला"),
                        WikiText("Sand", "மணல்", "रेत")
                    ),
                    correctIndex = 1
                )
            )
        ),

        // ==================== UN SDG GOALS ====================
        WikiArticle(
            id = "sdg_6",
            category = WikiCategory.UN_SDGS,
            badge = WikiText("UN SDG 6", "ஐ.நா. இலக்கு 6", "यूएन एसडीजी 6"),
            title = WikiText(
                "Clean Water & Sanitation",
                "தூய்மையான நீர் மற்றும் சுகாதாரம்",
                "स्वच्छ जल और स्वच्छता"
            ),
            summary = WikiText(
                "Leachate from unlined garbage dumps seeps into groundwater, lakes, and wells—directly threatening drinking water safety.",
                "பாதுகாப்பற்ற குப்பைக் கிடங்குகளிலிருந்து வழியும் நச்சு நீர் நிலத்தடி நீர், ஏரிகள் மற்றும் கிணறுகளில் கலந்து குடிநீர் பாதுகாப்பை அச்சுறுத்துகிறது.",
                "असुरक्षित कचरा ढेरों से रिसने वाला दूषित पानी भूजल, झीलों और कुओं को प्रदूषित कर पीने के पानी के लिए खतरा बनता है।"
            ),
            sections = listOf(
                WikiText(
                    "Hazardous paints, batteries, and medicines dumped in open drains contaminate local water bodies.",
                    "திறந்த கால்வாய்களில் கொட்டப்படும் வண்ணங்கள், மின்கலங்கள் மற்றும் மருந்துகள் அருகிலுள்ள நீர்நிலைகளை மாசுபடுத்துகின்றன.",
                    "खुली नालियों में फेंके गए पेंट, बैटरी और दवाइयाँ स्थानीय जल स्रोतों को ज़हरीला बनाते हैं।"
                )
            ),
            keyTakeaway = WikiText(
                "Clean streets keep storm drains open and protect community borewells and rivers.",
                "தூய்மையான தெருக்கள் மழைநீர் வடிகால்களைத் திறந்து வைத்து கிணறுகளையும் ஆறுகளையும் பாதுகாக்கின்றன.",
                "साफ़ गलियाँ बरसाती नालियों को खुला रखती हैं और बोरवेल व नदियों की रक्षा करती हैं।"
            ),
            citizenDuty = WikiText(
                "Never throw diapers, sanitary pads, oil, or medicines into toilets or stormwater drains.",
                "டயப்பர், சானிட்டரி நாப்கின், எண்ணெய் அல்லது மருந்துகளைக் கழிப்பறைகளிலோ மழைநீர் வடிகால்களிலோ ஒருபோதும் போடாதீர்கள்.",
                "डायपर, सैनिटरी पैड, तेल या दवाइयाँ कभी शौचालय या बरसाती नाली में न फेंकें।"
            ),
            penaltyNote = WikiText(
                "Discharging solid waste into drains violates municipal sanitation and water protection laws.",
                "வடிகால்களில் திடக் கழிவுகளைக் கொட்டுவது நகராட்சிச் சுகாதார மற்றும் நீர் பாதுகாப்புச் சட்டங்களுக்கு எதிரானது.",
                "नालियों में ठोस कचरा डालना नगर स्वच्छता और जल संरक्षण कानूनों का उल्लंघन है।"
            ),
            searchKeywords = "sdg 6 sdg6 clean water sanitation leachate drains"
        ),
        WikiArticle(
            id = "sdg_11",
            category = WikiCategory.UN_SDGS,
            badge = WikiText("UN SDG 11", "ஐ.நா. இலக்கு 11", "यूएन एसडीजी 11"),
            title = WikiText(
                "Sustainable Cities & Communities",
                "நிலையான நகரங்கள் மற்றும் சமூகங்கள்",
                "टिकाऊ शहर और समुदाय"
            ),
            summary = WikiText(
                "SDG 11 tracks municipal waste collection coverage and clean public air—turning urban wards into healthy, walkable neighborhoods.",
                "இலக்கு 11 நகராட்சி குப்பை சேகரிப்பு மற்றும் தூய்மையான காற்றைக் கண்காணித்து, வார்டுகளை ஆரோக்கியமான குடியிருப்புகளாக மாற்றுகிறது.",
                "एसडीजी 11 नगर निगम कचरा संग्रह और स्वच्छ वायु की निगरानी कर शहरों को स्वस्थ और सुरक्षित बनाता है।"
            ),
            sections = listOf(
                WikiText(
                    "Door-to-door segregated pickup and zero open burning eliminate foul odors, mosquitoes, and choking smoke.",
                    "வீடுதோறும் பிரித்தெடுத்துச் சேகரிப்பதும் திறந்தவெளி எரிப்பைத் தவிர்ப்பதும் துர்நாற்றம், கொசுக்கள் மற்றும் புகையை நீக்குகின்றன.",
                    "घर-घर से अलग कचरा संग्रह और खुले में जलाने पर रोक बदबू, मच्छरों और धुएँ को समाप्त करती है।"
                )
            ),
            keyTakeaway = WikiText(
                "Every citizen who reports missed pickups and avoids littering directly improves their ward's SDG 11 score.",
                "குப்பை வண்டி வராததைப் புகாரளித்து குப்பை போடுவதைத் தவிர்க்கும் ஒவ்வொரு குடிமகனும் தங்கள் வார்டை மேம்படுத்துகிறார்.",
                "छूटी गाड़ी की सूचना देने और गंदगी न फैलाने वाला हर नागरिक अपने वार्ड को बेहतर बनाता है।"
            ),
            citizenDuty = WikiText(
                "Hand over segregated bins to the daily van and report open burning or overflowing street bins promptly.",
                "தினசரி வண்டியில் பிரித்த குப்பையைக் கொடுத்து, எரிப்பு அல்லது நிரம்பிய தொட்டிகளை உடனே புகாரளியுங்கள்.",
                "दैनिक गाड़ी को अलग कचरा दें और खुले में जलते कचरे या भरे डिब्बे की तुरंत शिकायत करें।"
            ),
            penaltyNote = WikiText(
                "Open garbage burning is prohibited nationwide by environmental tribunal directives.",
                "திறந்தவெளியில் குப்பை எரிப்பது சுற்றுச்சூழல் தீர்ப்பாய ஆணைப்படி நாடு முழுவதும் தடைசெய்யப்பட்டுள்ளது.",
                "खुले में कचरा जलाना राष्ट्रीय पर्यावरण निर्देशों के तहत पूरे देश में प्रतिबंधित है।"
            ),
            searchKeywords = "sdg 11 sdg11 sustainable cities communities air quality burning"
        ),
        WikiArticle(
            id = "sdg_12",
            category = WikiCategory.UN_SDGS,
            badge = WikiText("UN SDG 12", "ஐ.நா. இலக்கு 12", "यूएन एसडीजी 12"),
            title = WikiText(
                "Responsible Consumption & Production",
                "பொறுப்பான நுகர்வு மற்றும் உற்பத்தி",
                "ज़िम्मेदार उपभोग और उत्पादन"
            ),
            summary = WikiText(
                "SDG 12 aims to halve food waste and drastically cut single-use trash through prevention, reuse, recycling, and producer responsibility.",
                "இலக்கு 12 உணவு விரயத்தைப் பாதியாகக் குறைக்கவும், தடுப்பு, மறுபயன்பாடு, மறுசுழற்சி மற்றும் உற்பத்தியாளர் பொறுப்பு மூலம் குப்பையைக் குறைக்கவும் இலக்கு வைக்கிறது.",
                "एसडीजी 12 भोजन की बर्बादी आधी करने और रोकथाम, पुनः उपयोग, पुनर्चक्रण व उत्पादक ज़िम्मेदारी से कचरा घटाने का लक्ष्य रखता है।"
            ),
            sections = listOf(
                WikiText(
                    "Target 12.3 cuts per-capita food waste in half; Target 12.5 promotes prevention, reduction, recycling, and reuse.",
                    "இலக்கு 12.3 உணவு விரயத்தைப் பாதியாகக் குறைக்கிறது; இலக்கு 12.5 தடுப்பு, குறைப்பு, மறுசுழற்சி மற்றும் மறுபயன்பாட்டை ஊக்குவிக்கிறது.",
                    "लक्ष्य 12.3 खाद्य बर्बादी को आधा करता है; लक्ष्य 12.5 रोकथाम, कमी, पुनर्चक्रण और पुनः उपयोग को बढ़ावा देता है।"
                ),
                WikiText(
                    "Extended Producer Responsibility (EPR) makes brands pay for collecting and recycling packaging, e-waste, and batteries.",
                    "நீட்டிக்கப்பட்ட உற்பத்தியாளர் பொறுப்புத் திட்டம், பொதிகள், மின்-கழிவு மற்றும் மின்கலங்களைத் திரும்பப் பெற நிறுவனங்களைப் பொறுப்பாக்குகிறது.",
                    "विस्तारित उत्पादक उत्तरदायित्व ब्रांडों को पैकेजिंग, ई-कचरा और बैटरी वापस लेकर पुनर्चक्रण कराने के लिए जवाबदेह बनाता है।"
                )
            ),
            keyTakeaway = WikiText(
                "Buying only what you need and composting kitchen peels is the fastest daily win for SDG 12.",
                "தேவையானதை மட்டும் வாங்குவதும் சமையலறைத் தோல்களை உரமாக்குவதும் இலக்கு 12-இன் எளிய தினசரி வெற்றியாகும்.",
                "केवल ज़रूरी चीज़ें खरीदना और रसोई के छिलकों की खाद बनाना एसडीजी 12 का सबसे आसान कदम है।"
            ),
            citizenDuty = WikiText(
                "Plan meals to cut food waste, donate surplus usable items via Reuse Corner, and sell clean recyclables.",
                "உணவு விரயத்தைக் குறைக்கத் திட்டமிடுங்கள், பயனுள்ள பொருட்களை மறுபயன்பாட்டுப் பகுதியில் பகிருங்கள், சுத்தமான பழைய பொருட்களை மறுசுழற்சிக்குக் கொடுங்கள்.",
                "खाद्य बर्बादी घटाने के लिए योजना बनाएँ, उपयोगी सामान साझा करें और साफ़ पुनर्चक्रण सामग्री कबाड़ी को दें।"
            ),
            penaltyNote = WikiText(
                "Bulk generators and producers face strict compliance audits and environmental compensation for missing EPR targets.",
                "பெரிய கழிவு உருவாக்குபவர்கள் மற்றும் உற்பத்தியாளர்கள் இலக்கைத் தவறவிட்டால் சுற்றுச்சூழல் இழப்பீடு செலுத்த நேரிடும்.",
                "बड़े कचरा जनक और उत्पादक लक्ष्य पूरा न करने पर पर्यावरण मुआवज़ा और जाँच के दायरे में आते हैं।"
            ),
            searchKeywords = "sdg 12 sdg12 responsible consumption production food waste epr",
            quiz = listOf(
                WikiQuizQuestion(
                    prompt = WikiText(
                        "What is the goal of SDG Target 12.3?",
                        "இலக்கு 12.3-இன் முக்கிய நோக்கம் என்ன?",
                        "एसडीजी लक्ष्य 12.3 का मुख्य उद्देश्य क्या है?"
                    ),
                    options = listOf(
                        WikiText("Halve per-capita food waste", "உணவு விரயத்தைப் பாதியாகக் குறைப்பது", "खाद्य बर्बादी को आधा करना"),
                        WikiText("Double plastic packaging", "நெகிழிப் பொதிகளை இரட்டிப்பாக்குவது", "प्लास्टिक पैकेजिंग दोगुनी करना"),
                        WikiText("Burn dry waste outdoors", "உலர் குப்பையை வெளியே எரிப்பது", "सूखा कचरा बाहर जलाना")
                    ),
                    correctIndex = 0
                ),
                WikiQuizQuestion(
                    prompt = WikiText(
                        "Who is responsible for collecting end-of-life packaging under EPR?",
                        "உற்பத்தியாளர் பொறுப்புத் திட்டத்தின்கீழ் பழைய பொதிகளைச் சேகரிக்கப் பொறுப்பேற்பவர் யார்?",
                        "विस्तारित उत्पादक उत्तरदायित्व के तहत पुरानी पैकेजिंग एकत्र करने की ज़िम्मेदारी किसकी है?"
                    ),
                    options = listOf(
                        WikiText("Only sanitation workers", "தூய்மைப் பணியாளர்கள் மட்டும்", "केवल सफ़ाई कर्मी"),
                        WikiText("Brands and producers", "நிறுவனங்கள் மற்றும் உற்பத்தியாளர்கள்", "ब्रांड और उत्पादक"),
                        WikiText("Nobody", "யாரும் இல்லை", "किसी की नहीं")
                    ),
                    correctIndex = 1
                )
            )
        ),
        WikiArticle(
            id = "sdg_13",
            category = WikiCategory.UN_SDGS,
            badge = WikiText("UN SDG 13", "ஐ.நா. இலக்கு 13", "यूएन एसडीजी 13"),
            title = WikiText(
                "Climate Action",
                "காலநிலை நடவடிக்கை",
                "जलवायु कार्रवाई"
            ),
            summary = WikiText(
                "Rotting food waste inside oxygen-starved landfills releases methane—a greenhouse gas far stronger than carbon dioxide in the short term.",
                "காற்றில்லாத குப்பைக் கிடங்குகளில் அழுகும் உணவுக் கழிவு மீத்தேன் வாயுவை வெளியிடுகிறது; இது குறுகிய காலத்தில் கார்பன் டை ஆக்சைடை விடப் பல மடங்கு வெப்பம் தரும்.",
                "बिना ऑक्सीजन के लैंडफिल में सड़ता खाना मीथेन छोड़ता है, जो थोड़े समय में कार्बन डाइऑक्साइड से कहीं अधिक गर्म करने वाली गैस है।"
            ),
            sections = listOf(
                WikiText(
                    "Home composting and bio-methanation capture carbon safely and prevent dangerous landfill fires.",
                    "வீட்டு உரம் தயாரிப்பும் உயிர்-மீத்தேன் ஆலைகளும் கார்பனைப் பாதுகாப்பாகச் சேமித்து குப்பைக் கிடங்குத் தீ விபத்துகளைத் தடுக்கின்றன.",
                    "घरेलू खाद और बायो-मिथेनेशन कार्बन को सुरक्षित रखकर लैंडफिल में आग लगने से बचाते हैं।"
                )
            ),
            keyTakeaway = WikiText(
                "Keeping organic scraps out of landfills directly cools our cities and lowers methane emissions.",
                "மக்கும் கழிவுகளைக் குப்பைக் கிடங்கிற்கு அனுப்பாமல் தடுப்பது மீத்தேன் வாயுவைக் குறைத்து நகரைக் குளிர்ச்சியாக வைத்திருக்கும்.",
                "जैविक कचरे को लैंडफिल से दूर रखना मीथेन उत्सर्जन घटाकर हमारे शहरों को ठंडा रखता है।"
            ),
            citizenDuty = WikiText(
                "Compost vegetable peels at home or always place them loose inside the green wet-waste bin.",
                "காய்கறித் தோல்களை வீட்டில் உரமாக்குங்கள் அல்லது நெகிழிப் பையின்றிப் பச்சைத் தொட்டியில் போடுங்கள்.",
                "सब्ज़ी के छिलकों की घर पर खाद बनाएँ या उन्हें बिना पॉलिथीन के हरे डिब्बे में डालें।"
            ),
            penaltyNote = WikiText(
                "Open burning releases black carbon soot that accelerates local heatwaves and lung illnesses.",
                "திறந்தவெளி எரிப்பு கரும்புகையை வெளியிட்டு வெப்பத்தையும் நுரையீரல் நோய்களையும் அதிகரிக்கிறது.",
                "खुले में जलाने से काला धुआँ निकलता है जो गर्मी और साँस की बीमारियाँ बढ़ाता है।"
            ),
            searchKeywords = "sdg 13 sdg13 climate action methane landfill carbon"
        ),
        WikiArticle(
            id = "sdg_14",
            category = WikiCategory.UN_SDGS,
            badge = WikiText("UN SDG 14", "ஐ.நா. இலக்கு 14", "यूएन एसडीजी 14"),
            title = WikiText(
                "Life Below Water",
                "நீருக்கடியில் வாழும் உயிரினங்கள்",
                "जल के नीचे जीवन"
            ),
            summary = WikiText(
                "Most marine plastic starts inland—carried by street drains and rivers into oceans where fish and turtles mistake it for food.",
                "கடலில் சேரும் பெரும்பாலான நெகிழி நிலத்திலிருந்து வடிகால்கள் மற்றும் ஆறுகள் வழியே சென்று மீன்கள் மற்றும் ஆமைகளுக்கு ஆபத்தாகிறது.",
                "समुद्री प्लास्टिक का बड़ा हिस्सा शहरों की नालियों और नदियों से बहकर समुद्र में पहुँचता है जहाँ मछलियाँ और कछुए इसे खा लेते हैं।"
            ),
            sections = listOf(
                WikiText(
                    "Tiny microplastics enter our food chain through seafood and table salt when packaging breaks down outdoors.",
                    "வெளியில் வீசப்படும் நெகிழிச் சிதைந்து நுண்ணிய துகள்களாக மாறி கடல் உணவு மற்றும் உப்பு வழியாக நம் உடலிலும் சேர்கின்றன.",
                    "बाहर फेंका गया प्लास्टिक टूटकर सूक्ष्म कणों में बदल जाता है और समुद्री भोजन व नमक से हमारे शरीर में पहुँचता है।"
                )
            ),
            keyTakeaway = WikiText(
                "Stopping one plastic wrapper on your street stops it from reaching the nearest river and ocean.",
                "உங்கள் தெருவில் ஒரு நெகிழித் தாளைக் கூடக் கீழே போடாமல் தடுப்பது அது ஆறு மற்றும் கடலை அடைவதைத் தடுக்கும்.",
                "अपनी गली में एक भी प्लास्टिक रैपर रोकना उसे नदी और समुद्र तक पहुँचने से बचाता है।"
            ),
            citizenDuty = WikiText(
                "Refuse thin carry bags, pick up stray plastic wrappers during cleanup drives, and keep dry waste dry.",
                "மெல்லிய நெகிழிப் பைகளைத் தவிருங்கள், தூய்மைப் பணிகளில் நெகிழிகளை அகற்றுங்கள், உலர் கழிவைத் தனியாக வையுங்கள்.",
                "पतली प्लास्टिक थैलियों को न कहें, सफ़ाई अभियानों में रैपर उठाएँ और सूखा कचरा अलग रखें।"
            ),
            penaltyNote = WikiText(
                "Littering near water bodies and beaches carries enhanced local body penalties.",
                "நீர்நிலைகள் மற்றும் கடற்கரை அருகே குப்பை கொட்டுவதற்குக் கூடுதல் அபராதம் விதிக்கப்படும்.",
                "जल स्रोतों और समुद्र तटों के पास कचरा फेंकने पर अधिक जुर्माना लगता है।"
            ),
            searchKeywords = "sdg 14 sdg14 ocean marine plastic microplastics rivers"
        ),
        WikiArticle(
            id = "sdg_15",
            category = WikiCategory.UN_SDGS,
            badge = WikiText("UN SDG 15", "ஐ.நா. இலக்கு 15", "यूएन एसडीजी 15"),
            title = WikiText(
                "Life on Land",
                "நிலத்தில் வாழும் உயிரினங்கள்",
                "भूमि पर जीवन"
            ),
            summary = WikiText(
                "Stray cattle and wildlife often swallow food tied inside plastic bags, while chemical dumping degrades fertile soil and native plants.",
                "நெகிழிப் பையில் கட்டி வீசப்படும் உணவைக் கால்நடைகளும் வனவிலங்குகளும் விழுங்கி உயிரிழக்கின்றன; வேதியியல் கழிவுகள் வளமான மண்ணைச் சிதைக்கின்றன.",
                "पॉलिथीन में बँधे खाने को आवारा पशु और वन्यजीव निगल लेते हैं, जबकि रासायनिक कचरा उपजाऊ मिट्टी को नष्ट कर देता है।"
            ),
            sections = listOf(
                WikiText(
                    "Returning compost to parks and home gardens rebuilds healthy soil organisms and supports urban trees.",
                    "உரத்தைப் பூங்காக்களுக்கும் வீட்டுத் தோட்டங்களுக்கும் இடுவது மண்ணின் வளத்தை மீட்டு நகர மரங்களை வளர்க்கிறது.",
                    "खाद को पार्कों और बगीचों में वापस डालने से मिट्टी का स्वास्थ्य सुधरता है और पेड़ मज़बूत होते हैं।"
                )
            ),
            keyTakeaway = WikiText(
                "Never tie kitchen food inside a plastic bag—one simple habit saves cattle and soil.",
                "சமையலறை உணவை ஒருபோதும் நெகிழிப் பையில் கட்டிப் போடாதீர்கள் — இந்த ஒரு பழக்கம் கால்நடைகளையும் மண்ணையும் காக்கும்.",
                "रसोई का खाना कभी प्लास्टिक की थैली में न बाँधें — यह छोटी आदत पशुओं और मिट्टी दोनों को बचाती है।"
            ),
            citizenDuty = WikiText(
                "Dispose of organic waste loose or in compostable bins and report illegal dumping in green belts.",
                "மக்கும் கழிவுகளைப் பையின்றிப் போட்டு, பசுமைப் பகுதிகளில் சட்டவிரோதக் குப்பை கொட்டுவதைப் புகாரளியுங்கள்.",
                "जैविक कचरा खुला डालें और हरे क्षेत्रों में अवैध कचरा डंपिंग की रिपोर्ट करें।"
            ),
            penaltyNote = WikiText(
                "Dumping debris or toxic waste in forests, wetlands, or open plots invites heavy environmental penalties.",
                "காடுகள், ஈரநிலங்கள் அல்லது திறந்த நிலங்களில் நச்சுக் கழிவுகளைக் கொட்டுவதற்குக் கடும் அபராதம் விதிக்கப்படும்.",
                "जंगल, आर्द्रभूमि या खुले मैदान में ज़हरीला कचरा फेंकने पर भारी पर्यावरण जुर्माना लगता है।"
            ),
            searchKeywords = "sdg 15 sdg15 life on land soil cattle plastic wildlife"
        ),

        // ==================== GLOBAL CONVENTIONS ====================
        WikiArticle(
            id = "conv_basel",
            category = WikiCategory.GLOBAL_CONVENTIONS,
            badge = WikiText("Global Treaty • 1989", "உலகளாவிய ஒப்பந்தம் • 1989", "वैश्विक संधि • 1989"),
            title = WikiText(
                "Basel Convention (Hazardous Waste)",
                "பேசல் ஒப்பந்தம் (அபாயகரக் கழிவு)",
                "बेसेल सम्मेलन (ख़तरनाक कचरा)"
            ),
            summary = WikiText(
                "The Basel Convention controls the cross-border movement of hazardous and e-waste so wealthy nations cannot dump toxic waste onto developing countries.",
                "வளர்ந்த நாடுகள் நச்சுக் கழிவுகளையும் மின்-கழிவுகளையும் வளரும் நாடுகளில் கொட்டாமல் தடுக்க எல்லை தாண்டிய அபாயகரக் கழிவு நகர்வை பேசல் ஒப்பந்தம் கட்டுப்படுத்துகிறது.",
                "बेसेल सम्मेलन सीमा पार ख़तरनाक और ई-कचरे की आवाजाही को नियंत्रित करता है ताकि विकसित देश विकासशील देशों में ज़हरीला कचरा न डंप करें।"
            ),
            sections = listOf(
                WikiText(
                    "Plastic Waste Amendments (2019): Require prior consent before exporting mixed or hard-to-recycle plastic scrap.",
                    "நெகிழித் திருத்தங்கள் (2019): கலந்த அல்லது மறுசுழற்சி செய்யக் கடினமான நெகிழிக் கழிவுகளை ஏற்றுமதி செய்ய முன்கூட்டிய அனுமதி கட்டாயம்.",
                    "प्लास्टिक संशोधन (2019): मिश्रित या कठिन प्लास्टिक कचरे के निर्यात से पहले पूर्व सहमति अनिवार्य है।"
                )
            ),
            keyTakeaway = WikiText(
                "Every country must handle its own hazardous and plastic waste safely rather than shipping it abroad.",
                "ஒவ்வொரு நாடும் தன் அபாயகர மற்றும் நெகிழிக் கழிவுகளை வெளிநாட்டிற்கு அனுப்பாமல் பாதுகாப்பாகக் கையாள வேண்டும்.",
                "हर देश को अपना ख़तरनाक और प्लास्टिक कचरा विदेश भेजने के बजाय सुरक्षित रूप से निपटाना चाहिए।"
            ),
            citizenDuty = WikiText(
                "Hand over old phones, batteries, and chemical tins only to authorized domestic recyclers.",
                "பழைய கைபேசிகள், மின்கலங்கள் மற்றும் வேதியியல் டப்பாக்களை அங்கீகரிக்கப்பட்ட மையங்களில் மட்டுமே ஒப்படையுங்கள்.",
                "पुराने फ़ोन, बैटरी और रासायनिक डिब्बे केवल अधिकृत पुनर्चक्रण केंद्रों को दें।"
            ),
            penaltyNote = WikiText(
                "Illegal transboundary export or import of hazardous waste is classified as a criminal act under the convention.",
                "சட்டவிரோதமாக அபாயகரக் கழிவுகளை இறக்குமதி அல்லது ஏற்றுமதி செய்வது குற்றச் செயலாகக் கருதப்படும்.",
                "ख़तरनाक कचरे का अवैध आयात-निर्यात संधि के तहत अपराध माना जाता है।"
            ),
            searchKeywords = "basel convention hazardous waste ewaste plastic amendments treaty",
            quiz = listOf(
                WikiQuizQuestion(
                    prompt = WikiText(
                        "What does the Basel Convention mainly prevent?",
                        "பேசல் ஒப்பந்தம் முக்கியமாக எதைத் தடுக்கிறது?",
                        "बेसेल सम्मेलन मुख्य रूप से किसे रोकता है?"
                    ),
                    options = listOf(
                        WikiText("Uncontrolled export/dumping of hazardous waste", "கட்டுப்பாடற்ற அபாயகரக் கழிவு ஏற்றுமதி மற்றும் கொட்டுதல்", "ख़तरनाक कचरे का अनियंत्रित निर्यात और डंपिंग"),
                        WikiText("Home composting", "வீட்டு உரம் தயாரிப்பு", "घरेलू खाद बनाना"),
                        WikiText("Paper recycling", "காகித மறுசுழற்சி", "कागज़ पुनर्चक्रण")
                    ),
                    correctIndex = 0
                ),
                WikiQuizQuestion(
                    prompt = WikiText(
                        "What did the 2019 Basel amendments add controls on?",
                        "2019 பேசல் திருத்தங்கள் எதன் மீது கட்டுப்பாடு விதித்தன?",
                        "2019 के बेसेल संशोधनों ने किस पर नियंत्रण जोड़ा?"
                    ),
                    options = listOf(
                        WikiText("Garden leaves", "தோட்ட இலைகள்", "बगीचे के पत्ते"),
                        WikiText("Mixed and hard-to-recycle plastic waste", "கலந்த மற்றும் மறுசுழற்சிக்குக் கடினமான நெகிழிக் கழிவு", "मिश्रित और कठिन प्लास्टिक कचरा"),
                        WikiText("Rainwater", "மழைநீர்", "बरसाती पानी")
                    ),
                    correctIndex = 1
                )
            )
        ),
        WikiArticle(
            id = "conv_stockholm",
            category = WikiCategory.GLOBAL_CONVENTIONS,
            badge = WikiText("Global Treaty • 2001", "உலகளாவிய ஒப்பந்தம் • 2001", "वैश्विक संधि • 2001"),
            title = WikiText(
                "Stockholm Convention (POPs)",
                "ஸ்டாக்ஹோம் ஒப்பந்தம் (நீடித்த நச்சுகள்)",
                "स्टॉकहोम सम्मेलन (स्थायी प्रदूषक)"
            ),
            summary = WikiText(
                "Protects human health and nature from Persistent Organic Pollutants (POPs)—toxic chemicals that remain in soil, water, and bodies for decades.",
                "மண், நீர் மற்றும் உயிரினங்களில் பல ஆண்டுகள் தங்கும் நீடித்த கரிம நச்சு வேதியியல் பொருட்களிலிருந்து மனிதர்களையும் இயற்கையையும் பாதுகாக்கிறது.",
                "मिट्टी, पानी और शरीर में दशकों तक बने रहने वाले स्थायी जैविक प्रदूषकों से मानव स्वास्थ्य और प्रकृति की रक्षा करता है।"
            ),
            sections = listOf(
                WikiText(
                    "Open burning of PVC plastics and mixed trash releases deadly dioxins and furans targeted for elimination under this treaty.",
                    "பி.வி.சி. நெகிழி மற்றும் கலந்த குப்பைகளைத் திறந்தவெளியில் எரிப்பது கொடிய டயாக்சின் நச்சு வாயுக்களை வெளியிடுகிறது.",
                    "पीवीसी प्लास्टिक और मिश्रित कचरे को खुले में जलाने से घातक डाइऑक्सिन गैसें निकलती हैं जिन्हें हटाना इस संधि का लक्ष्य है।"
                )
            ),
            keyTakeaway = WikiText(
                "Stopping open garbage burning is the most direct local action against dioxin pollution.",
                "திறந்தவெளி குப்பை எரிப்பை நிறுத்துவது டயாக்சின் மாசுபாட்டைத் தடுக்கும் நேரடி நடவடிக்கையாகும்.",
                "खुले में कचरा जलाना बंद करना डाइऑक्सिन प्रदूषण के ख़िलाफ़ सबसे सीधा स्थानीय कदम है।"
            ),
            citizenDuty = WikiText(
                "Never burn plastic wrappers, tires, or painted wood in street corners or backyards.",
                "தெரு முனைகளிலோ வீட்டுப் பின்புறத்திலோ நெகிழி, டயர் அல்லது வண்ணம் பூசிய மரங்களை ஒருபோதும் எரிக்காதீர்கள்.",
                "गली के कोने या आँगन में कभी प्लास्टिक, टायर या पेंट की गई लकड़ी न जलाएँ।"
            ),
            penaltyNote = WikiText(
                "Industrial emissions of listed POPs face strict national pollution board monitoring and bans.",
                "பட்டியலிடப்பட்ட நச்சு வேதிப்பொருட்களின் வெளியேற்றத்திற்குக் கடும் தடையும் மாசு கட்டுப்பாட்டுக் கண்காணிப்பும் உள்ளன.",
                "सूचीबद्ध स्थायी प्रदूषकों के उत्सर्जन पर सख़्त प्रतिबंध और प्रदूषण बोर्ड की निगरानी होती है।"
            ),
            searchKeywords = "stockholm convention pops dioxin furan burning persistent organic pollutants"
        ),
        WikiArticle(
            id = "conv_minamata",
            category = WikiCategory.GLOBAL_CONVENTIONS,
            badge = WikiText("Global Treaty • 2013", "உலகளாவிய ஒப்பந்தம் • 2013", "वैश्विक संधि • 2013"),
            title = WikiText(
                "Minamata Convention (Mercury)",
                "மினாமாட்டா ஒப்பந்தம் (பாதரசம்)",
                "मिनामाटा सम्मेलन (पारा)"
            ),
            summary = WikiText(
                "A global treaty to eliminate mercury emissions and safely handle mercury-containing products like broken CFL bulbs, thermometers, and old batteries.",
                "பாதரச வெளியேற்றத்தைக் குறைக்கவும், உடைந்த மின்விளக்குகள், வெப்பமானிகள் மற்றும் பழைய மின்கலங்களைப் பாதுகாப்பாகக் கையாளவும் உருவாக்கப்பட்ட உலக ஒப்பந்தம்.",
                "पारा उत्सर्जन घटाने और टूटे सीएफएल बल्ब, थर्मामीटर व पुरानी बैटरी जैसे पारा युक्त उत्पादों के सुरक्षित निपटान की वैश्विक संधि।"
            ),
            sections = listOf(
                WikiText(
                    "Even a tiny amount of broken bulb mercury can contaminate soil and water and harm brain development.",
                    "உடைந்த விளக்கிலிருந்து வரும் மிகச் சிறிய பாதரசமும் மண் மற்றும் நீரை மாசுபடுத்தி மூளை வளர்ச்சியைப் பாதிக்கும்.",
                    "टूटे बल्ब का बहुत थोड़ा-सा पारा भी मिट्टी व पानी को दूषित कर मस्तिष्क विकास को नुकसान पहुँचा सकता है।"
                )
            ),
            keyTakeaway = WikiText(
                "Keep broken CFL bulbs and mercury thermometers completely out of regular wet and dry bins.",
                "உடைந்த சி.எஃப்.எல். விளக்குகளையும் பாதரச வெப்பமானிகளையும் சாதாரண ஈர மற்றும் உலர் தொட்டிகளில் ஒருபோதும் போடாதீர்கள்.",
                "टूटे सीएफएल बल्ब और पारा थर्मामीटर कभी सामान्य गीले या सूखे डिब्बे में न डालें।"
            ),
            citizenDuty = WikiText(
                "Switch to LED bulbs and store broken bulbs or batteries separately for e-waste collection.",
                "எல்.ஈ.டி. விளக்குகளுக்கு மாறுங்கள்; உடைந்த விளக்கு மற்றும் மின்கலங்களை மின்-கழிவு சேகரிப்பிற்காகத் தனியாக வையுங்கள்.",
                "एलईडी बल्ब अपनाएँ और टूटे बल्ब व बैटरी को ई-कचरा संग्रह के लिए अलग रखें।"
            ),
            penaltyNote = WikiText(
                "Mixing mercury products with municipal trash violates hazardous and e-waste disposal rules.",
                "பாதரசப் பொருட்களைச் சாதாரண குப்பையில் கலப்பது அபாயகர மற்றும் மின்-கழிவு விதிகளை மீறுவதாகும்.",
                "पारा युक्त वस्तुएँ सामान्य कचरे में मिलाना ख़तरनाक और ई-कचरा नियमों का उल्लंघन है।"
            ),
            searchKeywords = "minamata convention mercury cfl thermometer bulbs ewaste"
        ),
        WikiArticle(
            id = "conv_rotterdam",
            category = WikiCategory.GLOBAL_CONVENTIONS,
            badge = WikiText("Global Treaty • 1998", "உலகளாவிய ஒப்பந்தம் • 1998", "वैश्विक संधि • 1998"),
            title = WikiText(
                "Rotterdam Convention (PIC)",
                "ரோட்டர்டாம் ஒப்பந்தம் (முன்கூட்டிய ஒப்புதல்)",
                "रॉटरडैम सम्मेलन (पूर्व सहमति)"
            ),
            summary = WikiText(
                "Creates a Prior Informed Consent (PIC) procedure for international trade in dangerous pesticides and industrial chemicals.",
                "அபாயகரமான பூச்சிக்கொல்லிகள் மற்றும் தொழிற்சாலை வேதிப்பொருட்களின் சர்வதேச வர்த்தகத்திற்கு முன்கூட்டிய தகவலறிந்த ஒப்புதல் முறையை உருவாக்குகிறது.",
                "ख़तरनाक कीटनाशकों और औद्योगिक रसायनों के अंतर्राष्ट्रीय व्यापार के लिए पूर्व सूचित सहमति प्रक्रिया तय करता है।"
            ),
            sections = listOf(
                WikiText(
                    "Importing countries receive clear hazard labels and safety instructions before approving shipments.",
                    "இறக்குமதி செய்யும் நாடுகளுக்கு அனுப்புமுன்பே தெளிவான ஆபத்துக் குறியீடுகளும் பாதுகாப்பு வழிமுறைகளும் வழங்கப்படுகின்றன.",
                    "आयात करने वाले देशों को अनुमति देने से पहले स्पष्ट ख़तरा लेबल और सुरक्षा निर्देश दिए जाते हैं।"
                )
            ),
            keyTakeaway = WikiText(
                "Transparency and warning labels save workers and farmers from toxic chemical accidents.",
                "வெளிப்படைத்தன்மையும் எச்சரிக்கைச் சீட்டுகளும் பணியாளர்களையும் விவசாயிகளையும் நச்சு விபத்துகளிலிருந்து காக்கின்றன.",
                "पारदर्शिता और चेतावनी लेबल कामगारों व किसानों को ज़हरीली दुर्घटनाओं से बचाते हैं।"
            ),
            citizenDuty = WikiText(
                "Keep chemical tins in original labeled containers and hand empty ones to special-care waste pickup.",
                "வேதியியல் டப்பாக்களைப் பெயர் அட்டையுடனே வைத்து, காலியானவற்றைச் சிறப்புக் கவனிப்புக் கழிவாக ஒப்படையுங்கள்.",
                "रासायनिक डिब्बों को मूल लेबल में रखें और खाली डिब्बों को विशेष देखभाल कचरे में दें।"
            ),
            penaltyNote = WikiText(
                "Untracked trade in PIC-listed chemicals violates national environmental and customs regulations.",
                "தகவல் இன்றிப் பட்டியலிடப்பட்ட வேதிப்பொருட்களைக் கையாள்வது சுற்றுச்சூழல் மற்றும் சுங்க விதிகளை மீறுவதாகும்.",
                "सूचीबद्ध रसायनों का बिना सूचना व्यापार पर्यावरण व सीमा शुल्क नियमों का उल्लंघन है।"
            ),
            searchKeywords = "rotterdam convention pic prior informed consent pesticides chemicals"
        ),
        WikiArticle(
            id = "conv_plastics",
            category = WikiCategory.GLOBAL_CONVENTIONS,
            badge = WikiText("UN Initiative • Ongoing", "ஐ.நா. முயற்சி • நடைபெறுகிறது", "यूएन पहल • जारी"),
            title = WikiText(
                "Global Plastics Treaty",
                "உலகளாவிய நெகிழி ஒப்பந்தம்",
                "वैश्विक प्लास्टिक संधि"
            ),
            summary = WikiText(
                "Nations are negotiating a legally binding UN instrument to end plastic pollution across its full lifecycle—from production and design to recycling and safe cleanup.",
                "உற்பத்தி மற்றும் வடிவமைப்பு முதல் மறுசுழற்சி மற்றும் பாதுகாப்பான அகற்றல் வரை நெகிழி மாசை முடிக்க நாடுகள் சட்டப்பூர்வ உலக ஒப்பந்தத்தைப் பேசி வருகின்றன.",
                "उत्पादन व डिज़ाइन से लेकर पुनर्चक्रण और सुरक्षित सफ़ाई तक प्लास्टिक प्रदूषण समाप्त करने के लिए देश कानूनी रूप से बाध्यकारी संधि पर बातचीत कर रहे हैं।"
            ),
            sections = listOf(
                WikiText(
                    "Focuses on phasing out problematic single-use plastics, toxic additives, and hard-to-recycle multilayer packaging.",
                    "சிக்கலான ஒருமுறை நெகிழி, நச்சுக் கலப்புகள் மற்றும் மறுசுழற்சிக்குக் கடினமான பல அடுக்கு பொதிகளைக் குறைப்பதில் கவனம் செலுத்துகிறது.",
                    "समस्याग्रस्त सिंगल-यूज़ प्लास्टिक, ज़हरीले योजक और कठिन बहु-स्तरीय पैकेजिंग को समाप्त करने पर केंद्रित है।"
                )
            ),
            keyTakeaway = WikiText(
                "Cutting plastic waste at the design and consumption stage is cheaper than cleaning rivers and seas later.",
                "ஆறுகளையும் கடல்களையும் பிறகு சுத்தம் செய்வதை விட வடிவமைப்பு மற்றும் நுகர்வு நிலையிலேயே நெகிழியைக் குறைப்பது எளிமையானது.",
                "नदियों और समुद्रों को बाद में साफ़ करने से बेहतर है कि शुरुआत में ही प्लास्टिक कम किया जाए।"
            ),
            citizenDuty = WikiText(
                "Switch to refillable steel bottles, avoid plastic cutlery, and rinse dry packaging for recycling.",
                "மீண்டும் நிரப்பும் எஃகுப் புட்டிகளைப் பயன்படுத்துங்கள், நெகிழிக் கரண்டிகளைத் தவிருங்கள், உலர் பொதிகளைக் கழுவி மறுசுழற்சிக்குக் கொடுங்கள்.",
                "दोबारा भरने वाली स्टील बोतल अपनाएँ, प्लास्टिक कटलरी से बचें और सूखी पैकेजिंग धोकर दें।"
            ),
            penaltyNote = WikiText(
                "National bans on single-use plastics already operate across India ahead of the final global treaty.",
                "உலக ஒப்பந்தத்திற்கு முன்பே இந்தியாவில் ஒருமுறை பயன்படுத்தும் நெகிழித் தடை நடைமுறையில் உள்ளது.",
                "वैश्विक संधि से पहले ही भारत में सिंगल-यूज़ प्लास्टिक पर प्रतिबंध लागू है।"
            ),
            searchKeywords = "global plastics treaty un inc single use multilayer packaging"
        ),

        // ==================== INDIA WASTE RULES HUB ====================
        WikiArticle(
            id = "india_swm_2026",
            category = WikiCategory.INDIA_RULES,
            badge = WikiText("SWM Rules 2026 • New", "திடக்கழிவு விதிகள் 2026 • புதியது", "ठोस अपशिष्ट नियम 2026 • नया"),
            title = WikiText(
                "Solid Waste Management Rules 2026",
                "திடக்கழிவு மேலாண்மை விதிகள் 2026",
                "ठोस अपशिष्ट प्रबंधन नियम 2026"
            ),
            summary = WikiText(
                "Builds on SWM Rules 2016 with upgraded 4-stream source segregation (Wet, Dry, Sanitary, Special Care) and Extended Bulk Waste Generator Responsibility.",
                "2016 விதிகளை மேம்படுத்தி 4-பிரிவு தரம் பிரிப்பு (ஈர, உலர், சுகாதார, சிறப்புக் கவனிப்பு) மற்றும் பெரிய கழிவு உருவாக்குபவர்களுக்கான நீட்டிக்கப்பட்ட பொறுப்பைக் கொண்டுவந்துள்ளது.",
                "2016 नियमों का विस्तार कर 4-धारा अलगाव (गीला, सूखा, स्वच्छता, विशेष देखभाल) और बड़े कचरा जनकों की विस्तारित ज़िम्मेदारी लागू करता है।"
            ),
            highlightStreams = true,
            sections = listOf(
                WikiText(
                    "New 4-Stream Segregation: (1) Wet/Biodegradable, (2) Dry/Recyclable, (3) Sanitary Waste, and (4) Special Care Waste (bulbs, paint, medicines, batteries).",
                    "புதிய 4-பிரிவு தரம் பிரிப்பு: (1) ஈர/மக்கும் கழிவு, (2) உலர்/மறுசுழற்சி, (3) சுகாதாரக் கழிவு, (4) சிறப்புக் கவனிப்புக் கழிவு (விளக்கு, வண்ணம், மருந்து, மின்கலம்).",
                    "नया 4-धारा अलगाव: (1) गीला/जैविक, (2) सूखा/पुनर्चक्रण, (3) स्वच्छता कचरा, (4) विशेष देखभाल कचरा (बल्ब, पेंट, दवाइयाँ, बैटरी)।"
                ),
                WikiText(
                    "Extended Bulk Waste Generator Responsibility: Campuses, apartments, and institutions generating 100+ kg/day OR spanning 20,000+ sq.m must register, process wet waste on-site, and ensure certified disposal.",
                    "பெரிய கழிவு உருவாக்குபவர் பொறுப்பு: நாளொன்றுக்கு 100+ கிலோ கழிவு அல்லது 20,000+ ச.மீ. பரப்பளவு கொண்ட வளாகங்கள் பதிவு செய்து ஈரக் கழிவை அங்கேயே செயலாக்க வேண்டும்.",
                    "बड़े कचरा जनक की ज़िम्मेदारी: 100+ किग्रा/दिन कचरा या 20,000+ वर्ग मी. वाले परिसरों को पंजीकरण कर गीला कचरा परिसर में ही निपटाना होगा।"
                ),
                WikiText(
                    "Compared to SWM Rules 2016: Moves beyond 3 bins to explicit Special Care streams, stricter digital traceability, and accountability for large societies and hotels.",
                    "2016 விதிகளுடன் ஒப்பீடு: 3 தொட்டிகளிலிருந்து சிறப்புக் கவனிப்புப் பிரிவிற்கும், டிஜிட்டல் கண்காணிப்பு மற்றும் பெரிய குடியிருப்புப் பொறுப்பிற்கும் மேம்படுத்தப்பட்டுள்ளது.",
                    "2016 नियमों की तुलना में: 3 डिब्बों से आगे बढ़कर स्पष्ट विशेष देखभाल धारा, डिजिटल निगरानी और बड़ी सोसायटी की जवाबदेही जोड़ता है।"
                )
            ),
            keyTakeaway = WikiText(
                "4-stream sorting at home and on-site processing by bulk generators (100+ kg/day or 20,000+ m²) form the core of SWM 2026.",
                "வீட்டில் 4-பிரிவு தரம் பிரிப்பும் பெரிய வளாகங்கள் (100+ கிலோ/நாள் அல்லது 20,000+ ச.மீ.) அங்கேயே செயலாக்குவதும் 2026 விதியின் மையமாகும்.",
                "घर पर 4-धारा अलगाव और बड़े परिसरों (100+ किग्रा/दिन या 20,000+ वर्ग मी.) में प्रसंस्करण SWM 2026 का केंद्र है।"
            ),
            citizenDuty = WikiText(
                "Maintain separate Wet, Dry, wrapped Sanitary, and Special Care bins—never mix toxic bulbs or pads into food waste.",
                "ஈர, உலர், காகிதத்தில் சுற்றிய சுகாதார மற்றும் சிறப்புக் கவனிப்புக் கழிவுகளைத் தனித்தனியாக வையுங்கள்.",
                "गीला, सूखा, लिपटा स्वच्छता और विशेष देखभाल कचरा अलग रखें — बल्ब या पैड खाने के कचरे में न मिलाएँ।"
            ),
            penaltyNote = WikiText(
                "Non-segregation, open dumping, and bulk generator non-compliance attract environmental compensation and municipal penalties.",
                "தரம் பிரிக்காமை, திறந்தவெளியில் கொட்டுதல் மற்றும் பெரிய வளாகங்களின் விதிமீறலுக்கு அபராதமும் சுற்றுச்சூழல் இழப்பீடும் விதிக்கப்படும்.",
                "अलग न करने, खुले में फेंकने और बड़े जनकों की चूक पर जुर्माना और पर्यावरण मुआवज़ा लागू होता है।"
            ),
            isLegalRule = true,
            searchKeywords = "swm 2026 solid waste management rules 4 stream bulk generator 100 kg 20000 sqm sanitary special care 2016",
            quiz = listOf(
                WikiQuizQuestion(
                    prompt = WikiText(
                        "Which 4 waste streams are mandated under SWM Rules 2026?",
                        "2026 விதிகளின்படி கட்டாயமாக்கப்பட்ட 4 கழிவு வகைகள் எவை?",
                        "SWM नियम 2026 के तहत कौन-सी 4 कचरा धाराएँ अनिवार्य हैं?"
                    ),
                    options = listOf(
                        WikiText("Wet, Dry, Sanitary, Special Care", "ஈர, உலர், சுகாதார, சிறப்புக் கவனிப்பு", "गीला, सूखा, स्वच्छता, विशेष देखभाल"),
                        WikiText("Plastic and Glass only", "நெகிழி மற்றும் கண்ணாடி மட்டும்", "केवल प्लास्टिक और काँच"),
                        WikiText("All mixed in one bag", "ஒரே பையில் அனைத்தும்", "सब एक थैले में")
                    ),
                    correctIndex = 0
                ),
                WikiQuizQuestion(
                    prompt = WikiText(
                        "What defines a Bulk Waste Generator threshold?",
                        "பெரிய கழிவு உருவாக்குபவரின் அளவுகோல் என்ன?",
                        "बड़े कचरा जनक की सीमा क्या है?"
                    ),
                    options = listOf(
                        WikiText("5 kg/day", "5 கிலோ/நாள்", "5 किग्रा/दिन"),
                        WikiText("100+ kg/day or 20,000+ m² campus", "100+ கிலோ/நாள் அல்லது 20,000+ ச.மீ. வளாகம்", "100+ किग्रा/दिन या 20,000+ वर्ग मी. परिसर"),
                        WikiText("Only airports", "விமான நிலையங்கள் மட்டும்", "केवल हवाई अड्डे")
                    ),
                    correctIndex = 1
                ),
                WikiQuizQuestion(
                    prompt = WikiText(
                        "Which item belongs in the Special Care stream?",
                        "சிறப்புக் கவனிப்புப் பிரிவில் சேரும் பொருள் எது?",
                        "विशेष देखभाल धारा में कौन-सी वस्तु आती है?"
                    ),
                    options = listOf(
                        WikiText("Vegetable peels", "காய்கறித் தோல்கள்", "सब्ज़ी के छिलके"),
                        WikiText("Expired medicines, paint tins & bulbs", "காலாவதியான மருந்து, வண்ண டப்பா & விளக்குகள்", "अवधि समाप्त दवा, पेंट व बल्ब"),
                        WikiText("Newspapers", "செய்தித்தாள்கள்", "अख़बार")
                    ),
                    correctIndex = 1
                )
            )
        ),
        WikiArticle(
            id = "india_swm_2016",
            category = WikiCategory.INDIA_RULES,
            badge = WikiText("SWM Rules 2016", "திடக்கழிவு விதிகள் 2016", "ठोस अपशिष्ट नियम 2016"),
            title = WikiText(
                "Solid Waste Management Rules 2016",
                "திடக்கழிவு மேலாண்மை விதிகள் 2016",
                "ठोस अपशिष्ट प्रबंधन नियम 2016"
            ),
            summary = WikiText(
                "The landmark 2016 baseline rules introduced 3-stream segregation, door-to-door collection, user fees, and banned open burning across India.",
                "இந்தியாவில் 3-பிரிவு தரம் பிரிப்பு, வீடுதோறும் சேகரிப்பு, பயனர் கட்டணம் மற்றும் திறந்தவெளி எரிப்புத் தடையை அறிமுகப்படுத்திய அடிப்படை விதிகள்.",
                "भारत में 3-धारा अलगाव, घर-घर संग्रह, उपयोगकर्ता शुल्क और खुले में जलाने पर प्रतिबंध शुरू करने वाले आधारभूत नियम।"
            ),
            sections = listOf(
                WikiText(
                    "Set the duties of urban local bodies, village panchayats, street vendors, and event organizers (100+ guests).",
                    "நகராட்சிகள், கிராம ஊராட்சிகள், தெருவோர வியாபாரிகள் மற்றும் 100+ விருந்தினர்கள் உள்ள விழா அமைப்பாளர்களின் கடமைகளை வகுத்தது.",
                    "नगर निकायों, ग्राम पंचायतों, रेहड़ी वालों और 100+ मेहमानों वाले आयोजनों के कर्तव्य तय किए।"
                )
            ),
            keyTakeaway = WikiText(
                "Waste segregation applies everywhere—homes, shops, street stalls, schools, and community events.",
                "வீடுகள், கடைகள், பள்ளிகள் மற்றும் விழாக்கள் என அனைத்திலும் குப்பை பிரிப்பு கட்டாயமாகும்.",
                "कचरा अलगाव घर, दुकान, स्कूल और समारोह — हर जगह लागू होता है।"
            ),
            citizenDuty = WikiText(
                "Pay notified collection user charges and never hand over unsegregated event trash.",
                "சேகரிப்புக் கட்டணத்தைச் செலுத்தி, விழாக் கழிவுகளையும் பிரித்து வழங்குங்கள்.",
                "निर्धारित संग्रह शुल्क दें और आयोजनों का कचरा अलग करके ही सौंपें।"
            ),
            penaltyNote = WikiText(
                "Spot fines are enforced by municipal bye-laws for littering, burning, or mixing waste.",
                "குப்பை கொட்டுதல், எரித்தல் அல்லது கலப்பதற்கு உள்ளாட்சித் துணைவிதிகளின்படி உடனடி அபராதம் விதிக்கப்படும்.",
                "गंदगी फैलाने, जलाने या कचरा मिलाने पर स्थानीय उपविधियों के तहत मौके पर जुर्माना लगता है।"
            ),
            isLegalRule = true,
            searchKeywords = "swm 2016 baseline 3 stream events user fee door to door"
        ),
        WikiArticle(
            id = "india_pwm",
            category = WikiCategory.INDIA_RULES,
            badge = WikiText("Plastic Rules", "நெகிழி விதிகள்", "प्लास्टिक नियम"),
            title = WikiText(
                "Plastic Waste Management Rules",
                "நெகிழி கழிவு மேலாண்மை விதிகள்",
                "प्लास्टिक अपशिष्ट प्रबंधन नियम"
            ),
            summary = WikiText(
                "Bans identified single-use plastic items, mandates minimum carry-bag thickness (120 microns), and requires brand EPR collection targets.",
                "ஒருமுறை பயன்படுத்தும் நெகிழிப் பொருட்களைத் தடைசெய்து, பை தடிமன் (120 மைக்ரான்) மற்றும் நிறுவனங்களின் மறுசுழற்சி இலக்கை கட்டாயமாக்குகிறது.",
                "चिह्नित सिंगल-यूज़ प्लास्टिक पर रोक लगाता है, थैली की न्यूनतम मोटाई (120 माइक्रोन) और ब्रांड ईपीआर लक्ष्य अनिवार्य करता है।"
            ),
            sections = listOf(
                WikiText(
                    "Banned SUP items include plastic straws, plates, cutlery, thermocol decor, candy sticks, and thin film wraps.",
                    "நெகிழி உறிஞ்சு குழல், தட்டுகள், கரண்டிகள், தெர்மோகோல் அலங்காரம் மற்றும் மெல்லிய நெகிழி உறைகள் தடைசெய்யப்பட்டுள்ளன.",
                    "प्लास्टिक स्ट्रॉ, प्लेट, कटलरी, थर्माकोल सजावट और पतली रैपिंग फ़िल्म प्रतिबंधित हैं।"
                )
            ),
            keyTakeaway = WikiText(
                "Ask for cloth or steel alternatives whenever shops offer thin plastic covers.",
                "கடைகளில் மெல்லிய நெகிழிப் பை வழங்கும்போது துணி அல்லது எஃகு மாற்றுகளைக் கேளுங்கள்.",
                "दुकानों पर पतली प्लास्टिक थैली मिलने पर कपड़े या स्टील का विकल्प चुनें।"
            ),
            citizenDuty = WikiText(
                "Rinse milk covers and dry wrappers so local recyclers and kabadiwalas can reclaim them.",
                "பால் பைகள் மற்றும் பொதிகளைக் கழுவி உலர்த்தி மறுசுழற்சியாளர்களிடம் ஒப்படையுங்கள்.",
                "दूध के पैकेट और रैपर धोकर सुखाएँ ताकि कबाड़ी उन्हें आसानी से पुनर्चक्रित कर सकें।"
            ),
            penaltyNote = WikiText(
                "Manufacturing, stocking, or selling banned single-use plastics carries heavy fines and closure notices.",
                "தடைசெய்யப்பட்ட நெகிழியைத் தயாரித்தல், சேமித்தல் அல்லது விற்பதற்குக் கடும் அபராதம் விதிக்கப்படும்.",
                "प्रतिबंधित प्लास्टिक बनाने, रखने या बेचने पर भारी जुर्माना और बंदी आदेश लग सकता है।"
            ),
            isLegalRule = true,
            searchKeywords = "plastic waste management rules sup ban 120 micron thermocol epr",
            quiz = listOf(
                WikiQuizQuestion(
                    prompt = WikiText(
                        "What is the minimum permitted carry-bag thickness?",
                        "அனுமதிக்கப்பட்ட குறைந்தபட்ச நெகிழிப் பை தடிமன் என்ன?",
                        "प्लास्टिक थैली की न्यूनतम अनुमत मोटाई कितनी है?"
                    ),
                    options = listOf(
                        WikiText("20 microns", "20 மைக்ரான்", "20 माइक्रोन"),
                        WikiText("120 microns", "120 மைக்ரான்", "120 माइक्रोन"),
                        WikiText("5 microns", "5 மைக்ரான்", "5 माइक्रोन")
                    ),
                    correctIndex = 1
                ),
                WikiQuizQuestion(
                    prompt = WikiText(
                        "Which of these is banned under SUP rules?",
                        "இவற்றில் எது ஒருமுறை நெகிழித் தடையின் கீழ் உள்ளது?",
                        "इनमें से कौन-सी वस्तु प्रतिबंधित है?"
                    ),
                    options = listOf(
                        WikiText("Cloth shopping bag", "துணிப் பை", "कपड़े का थैला"),
                        WikiText("Plastic straws & thermocol plates", "நெகிழி உறிஞ்சு குழல் & தெர்மோகோல் தட்டுகள்", "प्लास्टिक स्ट्रॉ व थर्माकोल प्लेट"),
                        WikiText("Steel tiffin box", "எஃகுப் பெட்டி", "स्टील का डिब्बा")
                    ),
                    correctIndex = 1
                )
            )
        ),
        WikiArticle(
            id = "india_ewaste",
            category = WikiCategory.INDIA_RULES,
            badge = WikiText("E-Waste Rules", "மின்-கழிவு விதிகள்", "ई-कचरा नियम"),
            title = WikiText(
                "E-Waste (Management) Rules",
                "மின்னணுக் கழிவு மேலாண்மை விதிகள்",
                "ई-कचरा प्रबंधन नियम"
            ),
            summary = WikiText(
                "Covers over 106 categories of electrical and electronic equipment with mandatory EPR recycling through authorized dismantlers.",
                "106-க்கும் மேற்பட்ட மின்னணுப் பொருட்களை அங்கீகரிக்கப்பட்ட மையங்கள் வழியே மறுசுழற்சி செய்ய உற்பத்தியாளர் பொறுப்பைக் கட்டாயமாக்குகிறது.",
                "106 से अधिक इलेक्ट्रॉनिक उपकरण श्रेणियों को अधिकृत पुनर्चक्रण केंद्रों द्वारा ईपीआर के तहत निपटाना अनिवार्य करता है।"
            ),
            sections = listOf(
                WikiText(
                    "Protects informal workers from toxic lead, cadmium, and acid leaching caused by open burning of wires.",
                    "கம்பிகளைத் திறந்தவெளியில் எரிப்பதால் ஏற்படும் ஈயம் மற்றும் அமில நச்சு ஆபத்துகளிலிருந்து தொழிலாளர்களைக் காக்கிறது.",
                    "तारों को खुले में जलाने से निकलने वाले सीसे और तेज़ाब के ख़तरे से कामगारों को बचाता है।"
                )
            ),
            keyTakeaway = WikiText(
                "Never throw chargers, phones, or circuit boards into household garbage bins.",
                "மின்னேற்றிகள், கைபேசிகள் அல்லது மின்பலகைகளை வீட்டுக் குப்பையில் ஒருபோதும் போடாதீர்கள்.",
                "चार्जर, फ़ोन या सर्किट बोर्ड कभी घरेलू कूड़ेदान में न डालें।"
            ),
            citizenDuty = WikiText(
                "Store dead electronics in a separate box and drop them at authorized e-waste drives or take-back stores.",
                "பழுதான மின்சாதனங்களைத் தனிப் பெட்டியில் சேமித்து அங்கீகரிக்கப்பட்ட மையங்களில் ஒப்படையுங்கள்.",
                "ख़राब इलेक्ट्रॉनिक सामान अलग डिब्बे में रखकर अधिकृत ई-कचरा केंद्र को दें।"
            ),
            penaltyNote = WikiText(
                "Unauthorized dismantling or dumping of e-waste incurs environmental compensation penalties.",
                "அங்கீகாரமற்ற மின்-கழிவுப் பிரிப்பு அல்லது கொட்டுதலுக்குச் சுற்றுச்சூழல் இழப்பீடு விதிக்கப்படும்.",
                "अनाधिकृत ई-कचरा निपटान या डंपिंग पर पर्यावरण मुआवज़ा लगता है।"
            ),
            isLegalRule = true,
            searchKeywords = "ewaste e-waste management rules chargers phones 106 epr recycler"
        ),
        WikiArticle(
            id = "india_bmw",
            category = WikiCategory.INDIA_RULES,
            badge = WikiText("Bio-Medical Rules", "மருத்துவக் கழிவு விதிகள்", "जैव-चिकित्सा नियम"),
            title = WikiText(
                "Bio-Medical Waste Rules",
                "உயிரி மருத்துவக் கழிவு விதிகள்",
                "जैव-चिकित्सा अपशिष्ट नियम"
            ),
            summary = WikiText(
                "Mandates 4 color-coded bags—Yellow, Red, White (sharps), and Blue (glassware)—to prevent infections from clinic and hospital waste.",
                "தொற்றுநோய்களைத் தடுக்க மருத்துவக் கழிவுகளுக்கு மஞ்சள், சிவப்பு, வெள்ளை மற்றும் நீல நிற 4 வகைப் பைகளைக் கட்டாயமாக்குகிறது.",
                "संक्रमण रोकने के लिए अस्पताल कचरे को पीला, लाल, सफ़ेद और नीला — 4 रंग के थैलों में बाँटना अनिवार्य करता है।"
            ),
            sections = listOf(
                WikiText(
                    "Yellow: soiled/anatomical/expired meds. Red: contaminated plastics/tubing. White: needles/sharps. Blue: broken vials/glass.",
                    "மஞ்சள்: காலாவதியான மருந்து/அழுக்குப் பொருட்கள். சிவப்பு: நெகிழிக் குழாய்கள். வெள்ளை: ஊசிகள். நீலம்: உடைந்த மருந்துப் புட்டிகள்.",
                    "पीला: खराब दवा/दोषित सामग्री। लाल: प्लास्टिक ट्यूब। सफ़ेद: सुइयाँ। नीला: टूटी काँच की शीशियाँ।"
                )
            ),
            keyTakeaway = WikiText(
                "Used needles and blood-stained bandages require puncture-proof, separate disposal.",
                "பயன்படுத்திய ஊசிகள் மற்றும் இரத்தக் கறைப் பட்டைகள் பாதுகாப்பாகத் தனியே அகற்றப்பட வேண்டும்.",
                "इस्तेमाल की गई सुइयों और पट्टियों का अलग और सुरक्षित निपटान आवश्यक है।"
            ),
            citizenDuty = WikiText(
                "At home, wrap used bandages, masks, or insulin sharps securely and place in sanitary/special care waste.",
                "வீட்டில் பயன்படுத்திய கட்டுத்துணி, முகக்கவசம் மற்றும் ஊசிகளைப் பாதுகாப்பாகச் சுற்றிச் சுகாதார/சிறப்புக் கழிவில் போடுங்கள்.",
                "घर पर पट्टियों, मास्क और सुइयों को सुरक्षित लपेटकर स्वच्छता या विशेष देखभाल कचरे में दें।"
            ),
            penaltyNote = WikiText(
                "Hospitals and labs mixing bio-medical waste with regular trash face license suspension and fines.",
                "மருத்துவக் கழிவைச் சாதாரண குப்பையில் கலக்கும் மருத்துவமனைகளுக்கு உரிம ரத்தும் அபராதமும் விதிக்கப்படும்.",
                "जैव-चिकित्सा कचरा सामान्य कचरे में मिलाने पर अस्पताल का लाइसेंस निलंबित और जुर्माना लग सकता है।"
            ),
            isLegalRule = true,
            searchKeywords = "bio-medical biomedical bmw yellow red white blue hospital needles sharps"
        ),
        WikiArticle(
            id = "india_cd",
            category = WikiCategory.INDIA_RULES,
            badge = WikiText("C&D Rules", "கட்டுமானக் கழிவு விதிகள்", "निर्माण कचरा नियम"),
            title = WikiText(
                "Construction & Demolition (C&D) Rules",
                "கட்டுமான மற்றும் இடிப்புக் கழிவு விதிகள்",
                "निर्माण और विध्वंस कचरा नियम"
            ),
            summary = WikiText(
                "Requires builders and homeowners to keep concrete, bricks, and rubble separate from household trash and route them for aggregate recycling.",
                "கட்டுமான இடிபாடுகள், செங்கல் மற்றும் கான்கிரீட் கழிவுகளை வீட்டுக் குப்பையுடன் கலக்காமல் மறுசுழற்சிக்கு அனுப்புவதைக் கட்டாயமாக்குகிறது.",
                "ईंट, कंक्रीट और मलबे को घरेलू कचरे से अलग रखकर पुनर्चक्रण हेतु भेजना अनिवार्य करता है।"
            ),
            sections = listOf(
                WikiText(
                    "Recycled rubble becomes paver blocks, road base material, and eco-bricks—reducing river sand mining.",
                    "மறுசுழற்சி செய்யப்பட்ட இடிபாடுகள் நடைபாதைக் கற்களாகவும் சாலைத் தளப் பொருட்களாகவும் மாறுகின்றன.",
                    "पुनर्चक्रित मलबा पेवर ब्लॉक और सड़क निर्माण सामग्री बनकर नदी रेत खनन को घटाता है।"
                )
            ),
            keyTakeaway = WikiText(
                "Never dump renovation debris on roadside footpaths or into neighborhood dustbins.",
                "வீட்டுப் புதுப்பிப்பு இடிபாடுகளைச் சாலையோர நடைபாதையிலோ பொதுத் தொட்டியிலோ கொட்டாதீர்கள்.",
                "मरम्मत का मलबा कभी सड़क किनारे या मोहल्ले के कूड़ेदान में न डालें।"
            ),
            citizenDuty = WikiText(
                "Book authorized municipal debris pickup whenever renovating rooms, tiles, or walls.",
                "வீட்டுப் புதுப்பிப்பு செய்யும்போது நகராட்சியின் அங்கீகரிக்கப்பட்ட இடிபாடு சேகரிப்பை முன்பதிவு செய்யுங்கள்.",
                "कमरा या दीवार की मरम्मत के दौरान नगर निगम का अधिकृत मलबा वाहन बुक करें।"
            ),
            penaltyNote = WikiText(
                "Blocking roads or drains with rubble incurs immediate removal charges and fines.",
                "இடிபாடுகளால் சாலை அல்லது வடிகாலை அடைத்தால் அகற்றும் செலவும் அபராதமும் வசூலிக்கப்படும்.",
                "मलबे से सड़क या नाली रोकने पर सफ़ाई खर्च और जुर्माना वसूला जाता है।"
            ),
            isLegalRule = true,
            searchKeywords = "c&d construction demolition debris rubble bricks concrete pavers"
        ),
        WikiArticle(
            id = "india_battery",
            category = WikiCategory.INDIA_RULES,
            badge = WikiText("Battery Rules", "மின்கல விதிகள்", "बैटरी नियम"),
            title = WikiText(
                "Battery Waste Management Rules",
                "மின்கல கழிவு மேலாண்மை விதிகள்",
                "बैटरी अपशिष्ट प्रबंधन नियम"
            ),
            summary = WikiText(
                "Covers EV, inverter, mobile, and dry-cell batteries under strict EPR recovery targets so lithium, cobalt, and lead are recycled safely.",
                "மின்வாகன, இன்வர்ட்டர், கைபேசி மற்றும் உலர் மின்கலங்களிலிருந்து லித்தியம், கோபால்ட் மற்றும் ஈயத்தைப் பாதுகாப்பாக மீட்கிறது.",
                "ईवी, इन्वर्टर, मोबाइल और ड्राई-सेल बैटरी से लिथियम, कोबाल्ट व सीसा सुरक्षित रूप से पुनर्चक्रित करने का नियम।"
            ),
            sections = listOf(
                WikiText(
                    "Prohibits sending spent batteries to landfills or open burning due to toxic heavy-metal leaks and fire risk.",
                    "தீ ஆபத்து மற்றும் கன உலோகக் கசிவால் பழைய மின்கலங்களைக் குப்பைக் கிடங்கிற்கு அனுப்புவது தடைசெய்யப்பட்டுள்ளது.",
                    "आग के ख़तरे और ज़हरीले रिसाव के कारण पुरानी बैटरी लैंडफिल में भेजना या जलाना प्रतिबंधित है।"
                )
            ),
            keyTakeaway = WikiText(
                "Every dead battery holds valuable metals and dangerous chemicals—keep it out of home bins.",
                "தீர்ந்த ஒவ்வொரு மின்கலத்திலும் மதிப்புமிக்க உலோகமும் நச்சும் உள்ளன — வீட்டுத் தொட்டியில் போடாதீர்கள்.",
                "हर खराब बैटरी में कीमती धातु और ख़तरनाक रसायन होते हैं — इसे सामान्य डिब्बे में न डालें।"
            ),
            citizenDuty = WikiText(
                "Tape battery terminals and drop dead cells at authorized dealers or collection boxes.",
                "மின்கல முனைகளில் டேப் ஒட்டி அங்கீகரிக்கப்பட்ட கடைகள் அல்லது சேகரிப்புப் பெட்டியில் ஒப்படையுங்கள்.",
                "बैटरी के सिरों पर टेप लगाकर अधिकृत विक्रेता या संग्रह बॉक्स में दें।"
            ),
            penaltyNote = WikiText(
                "Producers and recyclers failing EPR targets face strict environmental compensation fees.",
                "இலக்கைத் தவறவிடும் உற்பத்தியாளர்களுக்குச் சுற்றுச்சூழல் இழப்பீட்டுக் கட்டணம் விதிக்கப்படும்.",
                "लक्ष्य पूरा न करने वाले उत्पादकों पर पर्यावरण मुआवज़ा शुल्क लगता है।"
            ),
            isLegalRule = true,
            searchKeywords = "battery waste management rules lithium lead acid ev inverter epr"
        ),
        WikiArticle(
            id = "india_hwm",
            category = WikiCategory.INDIA_RULES,
            badge = WikiText("Hazardous Rules", "அபாயகர விதிகள்", "ख़तरनाक नियम"),
            title = WikiText(
                "Hazardous & Other Wastes Rules",
                "அபாயகர மற்றும் பிற கழிவு விதிகள்",
                "ख़तरनाक और अन्य अपशिष्ट नियम"
            ),
            summary = WikiText(
                "Regulates generation, storage, manifest tracking, and safe disposal of industrial toxic wastes, used oils, and solvents at authorized TSDF facilities.",
                "தொழிற்சாலை நச்சுக் கழிவுகள், பழைய எண்ணெய் மற்றும் கரைப்பான்களை அங்கீகரிக்கப்பட்ட மையங்களில் பாதுகாப்பாக அழிக்கக் கண்காணிப்பு முறையை வழங்குகிறது.",
                "औद्योगिक ज़हरीले कचरे, पुराने तेल और रसायनों के भंडारण, निगरानी और सुरक्षित निपटान को नियंत्रित करता है।"
            ),
            sections = listOf(
                WikiText(
                    "Implements Basel Convention obligations inside India by banning hazardous waste imports meant solely for disposal.",
                    "அழிப்பதற்காக மட்டுமே அபாயகரக் கழிவுகளை இறக்குமதி செய்வதைத் தடைசெய்து பேசல் ஒப்பந்தத்தை இந்தியாவில் செயல்படுத்துகிறது.",
                    "केवल निपटान के लिए ख़तरनाक कचरे के आयात पर रोक लगाकर भारत में बेसेल संधि लागू करता है।"
                )
            ),
            keyTakeaway = WikiText(
                "Paints, thinners, pesticides, and used motor oil must never enter drains or soil.",
                "வண்ணப் பூச்சு, தின்னர், பூச்சிக்கொல்லி மற்றும் பழைய இயந்திர எண்ணெயைக் கால்வாய் அல்லது மண்ணில் கொட்டக்கூடாது.",
                "पेंट, थिनर, कीटनाशक और पुराना इंजन तेल कभी नाली या मिट्टी में नहीं डालना चाहिए।"
            ),
            citizenDuty = WikiText(
                "Use up leftover paint safely and route chemical tins to special-care waste pickup.",
                "மீதமுள்ள வண்ணத்தைப் பாதுகாப்பாகப் பயன்படுத்தி, வேதியியல் டப்பாக்களைச் சிறப்புக் கவனிப்புப் பிரிவில் ஒப்படையுங்கள்.",
                "बचा पेंट सुरक्षित रूप से उपयोग करें और खाली डिब्बे विशेष देखभाल संग्रह में दें।"
            ),
            penaltyNote = WikiText(
                "Illegal dumping of hazardous waste attracts severe penalties under the Environment (Protection) Act.",
                "அபாயகரக் கழிவைச் சட்டவிரோதமாகக் கொட்டுவது சுற்றுச்சூழல் பாதுகாப்புச் சட்டத்தின் கீழ் கடும் தண்டனைக்குரியது.",
                "ख़तरनाक कचरे की अवैध डंपिंग पर पर्यावरण संरक्षण अधिनियम के तहत कड़ी सज़ा मिलती है।"
            ),
            isLegalRule = true,
            searchKeywords = "hazardous waste rules hwm manifest oil solvent paint tsdf environment protection act"
        )
    )
}
