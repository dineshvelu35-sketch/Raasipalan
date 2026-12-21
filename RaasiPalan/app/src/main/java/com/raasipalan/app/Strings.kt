package com.raasipalan.app

import java.util.Locale

/** Language indices: 0 = English, 1 = Tamil, 2 = Telugu, 3 = Hindi. */
object L {
    val NAMES = arrayOf("English", "தமிழ்", "తెలుగు", "हिन्दी")
    val ORDER = listOf(1, 0, 2, 3) // display order in Settings: Tamil, English, Telugu, Hindi
    val LOCALES = arrayOf(Locale("en"), Locale("ta"), Locale("te"), Locale("hi"))
    fun t(k: String, l: Int): String = UI[k]?.get(l) ?: k
    fun f(k: String, l: Int, vararg a: Any): String { var s = t(k, l); a.forEachIndexed { i, x -> s = s.replace("{$i}", x.toString()) }; return s }

    val GLYPH = arrayOf("♈", "♉", "♊", "♋", "♌", "♍", "♎", "♏", "♐", "♑", "♒", "♓")

    val RAASI = arrayOf(
        arrayOf("Mesha", "Rishabha", "Mithuna", "Kataka", "Simha", "Kanya", "Thula", "Vrischika", "Dhanus", "Makara", "Kumbha", "Meena"),
        arrayOf("மேஷம்", "ரிஷபம்", "மிதுனம்", "கடகம்", "சிம்மம்", "கன்னி", "துலாம்", "விருச்சிகம்", "தனுசு", "மகரம்", "கும்பம்", "மீனம்"),
        arrayOf("మేషం", "వృషభం", "మిథునం", "కర్కాటకం", "సింహం", "కన్య", "తుల", "వృశ్చికం", "ధనుస్సు", "మకరం", "కుంభం", "మీనం"),
        arrayOf("मेष", "वृषभ", "मिथुन", "कर्क", "सिंह", "कन्या", "तुला", "वृश्चिक", "धनु", "मकर", "कुंभ", "मीन")
    )
    val NAK = arrayOf(
        arrayOf("Ashwini", "Bharani", "Krittika", "Rohini", "Mrigashira", "Ardra", "Punarvasu", "Pushya", "Ashlesha", "Magha", "Purva Phalguni", "Uttara Phalguni", "Hasta", "Chitra", "Swati", "Vishakha", "Anuradha", "Jyeshtha", "Mula", "Purva Ashadha", "Uttara Ashadha", "Shravana", "Dhanishta", "Shatabhisha", "Purva Bhadrapada", "Uttara Bhadrapada", "Revati"),
        arrayOf("அசுவினி", "பரணி", "கார்த்திகை", "ரோகிணி", "மிருகசீரிடம்", "திருவாதிரை", "புனர்பூசம்", "பூசம்", "ஆயில்யம்", "மகம்", "பூரம்", "உத்திரம்", "அஸ்தம்", "சித்திரை", "சுவாதி", "விசாகம்", "அனுஷம்", "கேட்டை", "மூலம்", "பூராடம்", "உத்திராடம்", "திருவோணம்", "அவிட்டம்", "சதயம்", "பூரட்டாதி", "உத்திரட்டாதி", "ரேவதி"),
        arrayOf("అశ్విని", "భరణి", "కృత్తిక", "రోహిణి", "మృగశిర", "ఆరుద్ర", "పునర్వసు", "పుష్యమి", "ఆశ్లేష", "మఘ", "పూర్వ ఫల్గుణి", "ఉత్తర ఫల్గుణి", "హస్త", "చిత్త", "స్వాతి", "విశాఖ", "అనూరాధ", "జ్యేష్ఠ", "మూల", "పూర్వాషాఢ", "ఉత్తరాషాఢ", "శ్రవణం", "ధనిష్ఠ", "శతభిషం", "పూర్వాభాద్ర", "ఉత్తరాభాద్ర", "రేవతి"),
        arrayOf("अश्विनी", "भरणी", "कृत्तिका", "रोहिणी", "मृगशिरा", "आर्द्रा", "पुनर्वसु", "पुष्य", "आश्लेषा", "मघा", "पूर्वा फाल्गुनी", "उत्तरा फाल्गुनी", "हस्त", "चित्रा", "स्वाति", "विशाखा", "अनुराधा", "ज्येष्ठा", "मूल", "पूर्वाषाढ़ा", "उत्तराषाढ़ा", "श्रवण", "धनिष्ठा", "शतभिषा", "पूर्वाभाद्रपदा", "उत्तराभाद्रपदा", "रेवती")
    )
    // order: Sun, Moon, Mars, Mercury, Jupiter, Venus, Saturn, Rahu, Ketu
    val PLANET = arrayOf(
        arrayOf("Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn", "Rahu", "Ketu"),
        arrayOf("சூரியன்", "சந்திரன்", "செவ்வாய்", "புதன்", "குரு", "சுக்கிரன்", "சனி", "ராகு", "கேது"),
        arrayOf("సూర్యుడు", "చంద్రుడు", "కుజుడు", "బుధుడు", "గురుడు", "శుక్రుడు", "శని", "రాహువు", "కేతువు"),
        arrayOf("सूर्य", "चंद्र", "मंगल", "बुध", "गुरु", "शुक्र", "शनि", "राहु", "केतु")
    )
    val COLOUR = arrayOf(
        arrayOf("Red", "Green", "Blue", "Yellow", "White", "Orange", "Pink", "Purple", "Black"),
        arrayOf("சிவப்பு", "பச்சை", "நீலம்", "மஞ்சள்", "வெள்ளை", "ஆரஞ்சு", "இளஞ்சிவப்பு", "ஊதா", "கருப்பு"),
        arrayOf("ఎరుపు", "ఆకుపచ్చ", "నీలం", "పసుపు", "తెలుపు", "నారింజ", "గులాబీ", "ఊదా", "నలుపు"),
        arrayOf("लाल", "हरा", "नीला", "पीला", "सफेद", "नारंगी", "गुलाबी", "बैंगनी", "काला")
    )
    val SWATCH = longArrayOf(0xFFE53935, 0xFF43A047, 0xFF1E88E5, 0xFFFDD835, 0xFFF5F5F5, 0xFFFB8C00, 0xFFEC407A, 0xFF8E24AA, 0xFF212121)
    // Short planet labels for the chart: Su Mo Ma Me Ju Ve Sa Ra Ke
    val ABBR = arrayOf(
        arrayOf("Su", "Mo", "Ma", "Me", "Ju", "Ve", "Sa", "Ra", "Ke"),
        arrayOf("சூ", "சந்", "செ", "பு", "கு", "சு", "ச", "ரா", "கே"),
        arrayOf("సూ", "చం", "కు", "బు", "గు", "శు", "శ", "రా", "కే"),
        arrayOf("सू", "चं", "मं", "बु", "गु", "शु", "श", "रा", "के")
    )
    val LAGNA_ABBR = arrayOf("Lg", "ல", "ల", "ल")
    val RETRO = arrayOf("(R)", "(வ)", "(వ)", "(व)")

    private val UI: Map<String, Array<String>> = mapOf(
        "app" to arrayOf("Raasi Palan", "ராசி பலன்", "రాశి ఫలాలు", "राशिफल"),
        "home" to arrayOf("Home", "முகப்பு", "హోమ్", "होम"),
        "jaathagam" to arrayOf("Jaathagam", "ஜாதகம்", "జాతకం", "जन्म कुंडली"),
        "settings" to arrayOf("Settings", "அமைப்புகள்", "సెట్టింగ్‌లు", "सेटिंग्स"),
        "today" to arrayOf("Today", "இன்று", "ఈ రోజు", "आज"),
        "tomorrow" to arrayOf("Tomorrow", "நாளை", "రేపు", "कल"),
        "nextMonth" to arrayOf("Next Month", "அடுத்த மாதம்", "వచ్చే నెల", "अगला महीना"),
        "pick" to arrayOf("Pick date", "தேதி தேர்வு", "తేదీ ఎంచుకోండి", "तारीख चुनें"),
        "back" to arrayOf("Back", "பின்", "వెనుక", "वापस"),
        "general" to arrayOf("General", "பொது பலன்", "సాధారణ ఫలితం", "सामान्य"),
        "career" to arrayOf("Career & Education", "தொழில் & கல்வி", "ఉద్యోగం & విద్య", "करियर और शिक्षा"),
        "finance" to arrayOf("Finance & Wealth", "நிதி & செல்வம்", "ఆర్థికం & సంపద", "धन और वित्त"),
        "love" to arrayOf("Love & Relationships", "காதல் & உறவு", "ప్రేమ & సంబంధాలు", "प्रेम और रिश्ते"),
        "health" to arrayOf("Family & Health", "குடும்பம் & ஆரோக்கியம்", "కుటుంబం & ఆరోగ్యం", "परिवार और स्वास्थ्य"),
        "luckyNum" to arrayOf("Lucky number", "அதிர்ஷ்ட எண்", "అదృష్ట సంఖ్య", "शुभ अंक"),
        "luckyCol" to arrayOf("Lucky colour", "அதிர்ஷ்ட நிறம்", "అదృష్ట రంగు", "शुभ रंग"),
        "dob" to arrayOf("Date of birth", "பிறந்த தேதி", "పుట్టిన తేదీ", "जन्म तिथि"),
        "tob" to arrayOf("Time of birth", "பிறந்த நேரம்", "పుట్టిన సమయం", "जन्म समय"),
        "city" to arrayOf("Place of birth", "பிறந்த இடம்", "పుట్టిన ప్రదేశం", "जन्म स्थान"),
        "lat" to arrayOf("Latitude", "அட்சரேகை", "అక్షాంశం", "अक्षांश"),
        "lon" to arrayOf("Longitude", "தீர்க்கரேகை", "రేఖాంశం", "देशांतर"),
        "tz" to arrayOf("UTC +", "UTC +", "UTC +", "UTC +"),
        "calc" to arrayOf("Calculate", "கணக்கிடு", "లెక్కించు", "गणना करें"),
        "raasi" to arrayOf("Raasi", "ராசி", "రాశి", "राशि"),
        "nak" to arrayOf("Natchathiram", "நட்சத்திரம்", "నక్షత్రం", "नक्षत्र"),
        "pada" to arrayOf("Pada", "பாதம்", "పాదం", "चरण"),
        "lagnam" to arrayOf("Lagnam", "லக்னம்", "లగ్నం", "लग्न"),
        "chart" to arrayOf("Jaathagam chart", "ஜாதக கட்டம்", "జాతక చక్రం", "कुंडली चक्र"),
        "planets" to arrayOf("Planetary positions", "கிரக நிலை", "గ్రహ స్థితులు", "ग्रह स्थिति"),
        "dasha" to arrayOf("Vimshottari Dasha", "விம்சோத்தரி தசை", "వింశోత్తరి దశ", "विंशोत्तरी दशा"),
        "lang" to arrayOf("Language", "மொழி", "భాష", "भाषा"),
        "theme" to arrayOf("Theme", "தோற்றம்", "థీమ్", "थीम"),
        "system" to arrayOf("System default", "சாதன இயல்பு", "సిస్టమ్ డిఫాల్ట్", "सिस्टम डिफ़ॉल्ट"),
        "light" to arrayOf("Light", "வெளிச்சம்", "లైట్", "लाइट"),
        "dark" to arrayOf("Dark", "இருள்", "డార్క్", "डार्क"),
        "building" to arrayOf("Preparing offline data (first launch only)…", "ஆஃப்லைன் தரவு தயாராகிறது (முதல் முறை மட்டும்)…", "ఆఫ్‌లైన్ డేటా సిద్ధమవుతోంది (మొదటిసారి మాత్రమే)…", "ऑफ़लाइन डेटा तैयार हो रहा है (केवल पहली बार)…"),
        "note" to arrayOf(
            "Predictions are worked out from the real planetary positions (Lahiri, sidereal) using traditional gochara rules counted from your Moon sign. There is no random element. For guidance only. Everything runs offline.",
            "உண்மையான கிரக நிலைகளிலிருந்து (லகிரி அயனாம்சம்), உங்கள் ராசியிலிருந்து எண்ணும் பாரம்பரிய கோசார விதிகளின்படி கணிக்கப்பட்ட பலன்கள். இதில் தற்செயல் எதுவும் இல்லை. வழிகாட்டுதலுக்கு மட்டும். அனைத்தும் இணையம் இல்லாமல் இயங்கும்.",
            "నిజమైన గ్రహ స్థితుల (లాహిరి అయనాంశ) ఆధారంగా, మీ రాశి నుండి లెక్కించే సంప్రదాయ గోచార నియమాలతో రూపొందిన ఫలితాలు. ఇందులో యాదృచ్ఛికం ఏమీ లేదు. మార్గదర్శనం కోసం మాత్రమే. అంతా ఆఫ్‌లైన్‌లో పనిచేస్తుంది.",
            "वास्तविक ग्रह स्थितियों (लाहिड़ी अयनांश) से, आपकी चंद्र राशि से गिने जाने वाले पारंपरिक गोचर नियमों द्वारा निकाले गए फल। इनमें कुछ भी यादृच्छिक नहीं है। केवल मार्गदर्शन के लिए। सब कुछ ऑफ़लाइन चलता है।"
        ),
        "yourRaasi" to arrayOf("Your raasi", "உங்கள் ராசி", "మీ రాశి", "आपकी राशि"),
        "whyDay" to arrayOf("Moon in {0} · your house {1}", "சந்திரன் {0} ராசியில் · உங்கள் {1}ஆம் இடம்", "చంద్రుడు {0}లో · మీకు {1}వ స్థానం", "चंद्रमा {0} में · आपका {1}वाँ भाव"),
        "whyMonth" to arrayOf("Sun in {0} · your house {1}", "சூரியன் {0} ராசியில் · உங்கள் {1}ஆம் இடம்", "సూర్యుడు {0}లో · మీకు {1}వ స్థానం", "सूर्य {0} में · आपका {1}वाँ भाव"),
        "skyToday" to arrayOf("Today's Moon: {0}, {1} nakshatra", "இன்றைய சந்திரன்: {0}, {1} நட்சத்திரம்", "నేటి చంద్రుడు: {0}, {1} నక్షత్రం", "आज का चंद्रमा: {0}, {1} नक्षत्र"),
        "luckyWhy" to arrayOf("Ruled by {0}", "அதிபதி: {0}", "అధిపతి: {0}", "स्वामी: {0}"),
        "alerts" to arrayOf("Alerts", "முக்கியக் குறிப்புகள்", "ముఖ్య సూచనలు", "मुख्य सूचनाएँ"),
        "bhukti" to arrayOf("Bhukti (sub-periods) of the current dasha", "தற்போதைய தசையின் புக்திகள்", "ప్రస్తుత దశలో అంతర్దశలు", "वर्तमान दशा की अंतर्दशाएँ"),
        "range" to arrayOf("Covers {0}–{1}", "{0}–{1} வரை", "{0}–{1} వరకు", "{0}–{1} तक"),
        "retroNote" to arrayOf("{0} = retrograde", "{0} = வக்கிரம்", "{0} = వక్రం", "{0} = वक्री"),
        "shareText" to arrayOf("Share as text", "உரையாகப் பகிர்", "టెక్స్ట్‌గా షేర్ చేయండి", "टेक्स्ट के रूप में शेयर करें"),
        "shareImage" to arrayOf("Share as image", "படமாகப் பகிர்", "చిత్రంగా షేర్ చేయండి", "छवि के रूप में शेयर करें"),
        "shareVia" to arrayOf("Share via", "இதன்வழி பகிர்", "దీని ద్వారా షేర్ చేయండి", "इसके ज़रिए शेयर करें"),
        "country" to arrayOf("Country", "நாடு", "దేశం", "देश"),
        "india" to arrayOf("India", "இந்தியா", "భారతదేశం", "भारत"),
        "abroad" to arrayOf("Abroad", "வெளிநாடு", "విదేశం", "विदेश"),
        "state" to arrayOf("State / UT", "மாநிலம்", "రాష్ట్రం", "राज्य"),
        "district" to arrayOf("District", "மாவட்டம்", "జిల్లా", "जिला"),
        "town" to arrayOf("Town / Area (optional)", "ஊர் / பகுதி (விருப்பம்)", "ఊరు / ప్రాంతం (ఐచ్ఛికం)", "गाँव/क्षेत्र (वैकल्पिक)"),
        "selected" to arrayOf("Selected", "தேர்ந்தெடுக்கப்பட்டது", "ఎంచుకున్నది", "चयनित"),

        // Jaathagam > Share as PDF
        "sharePdf" to arrayOf("Share as PDF", "PDF ஆகப் பகிர்", "PDFగా షేర్ చేయండి", "PDF के रूप में शेयर करें"),
        "pdfFail" to arrayOf(
            "Couldn't create the PDF. Please try again.",
            "PDF உருவாக்க முடியவில்லை. மீண்டும் முயலுங்கள்.",
            "PDF తయారు చేయలేకపోయాం. మళ్ళీ ప్రయత్నించండి.",
            "PDF नहीं बन सका। कृपया फिर से कोशिश करें।"
        ),
        "birthDetails" to arrayOf("Birth details", "பிறப்பு விவரங்கள்", "జనన వివరాలు", "जन्म विवरण"),
        "planet" to arrayOf("Planet", "கிரகம்", "గ్రహం", "ग्रह"),
        "period" to arrayOf("Period", "காலம்", "కాలం", "अवधि"),

        // Settings > More
        "more" to arrayOf("More", "மேலும்", "మరిన్ని", "और"),
        "refer" to arrayOf("Refer a friend", "நண்பருக்குப் பரிந்துரைக்க", "స్నేహితుడికి సిఫార్సు చేయండి", "मित्र को सुझाएँ"),
        "referSub" to arrayOf(
            "Send Raasi Palan on WhatsApp or any app",
            "WhatsApp அல்லது எந்தச் செயலியிலும் அனுப்புங்கள்",
            "WhatsApp లేదా ఏ యాప్‌లోనైనా పంపండి",
            "WhatsApp या किसी भी ऐप से भेजें"
        ),
        "moreApps" to arrayOf("Explore more apps", "எங்கள் மற்ற செயலிகள்", "మా ఇతర యాప్‌లు", "हमारे और ऐप्स"),
        "moreAppsSub" to arrayOf(
            "Our other apps on Google Play",
            "Google Play-இல் எங்கள் பிற செயலிகள்",
            "Google Playలో మా ఇతర యాప్‌లు",
            "Google Play पर हमारे अन्य ऐप्स"
        ),
        "privacy" to arrayOf("Privacy policy", "தனியுரிமைக் கொள்கை", "గోప్యతా విధానం", "गोपनीयता नीति"),
        "privacySub" to arrayOf(
            "Works offline and collects no data",
            "இணையமின்றி இயங்கும், எந்தத் தரவும் சேகரிக்காது",
            "ఆఫ్‌లైన్‌లో పనిచేస్తుంది, ఏ డేటానూ సేకరించదు",
            "ऑफ़लाइन चलता है, कोई डेटा नहीं लेता"
        ),
        "shareBody" to arrayOf(
            "Daily raasi palan and your own jaathagam in Tamil, English, Telugu and Hindi. Works fully offline.",
            "தினசரி ராசி பலனும் உங்கள் ஜாதகமும் தமிழ், ஆங்கிலம், தெலுங்கு, இந்தியில். இணையம் இல்லாமலே இயங்கும்.",
            "రోజువారీ రాశి ఫలాలు, మీ జాతకం తెలుగు, తమిళం, ఇంగ్లీష్, హిందీలో. పూర్తిగా ఆఫ్‌లైన్‌లో పనిచేస్తుంది.",
            "रोज़ का राशिफल और आपकी जन्म कुंडली हिंदी, तमिल, तेलुगु और अंग्रेज़ी में। पूरी तरह ऑफ़लाइन चलता है।"
        ),
        "download" to arrayOf("Download", "பதிவிறக்க", "డౌన్‌లోడ్", "डाउनलोड"),
        "noApp" to arrayOf(
            "No app found to open this link",
            "இந்த இணைப்பைத் திறக்க செயலி இல்லை",
            "ఈ లింక్ తెరవడానికి యాప్ లేదు",
            "यह लिंक खोलने के लिए कोई ऐप नहीं मिला"
        ),
        "linkSoon" to arrayOf(
            "This link isn't available yet",
            "இந்த இணைப்பு இன்னும் கிடைக்கவில்லை",
            "ఈ లింక్ ఇంకా అందుబాటులో లేదు",
            "यह लिंक अभी उपलब्ध नहीं है"
        ),
        "policyMissing" to arrayOf(
            "The privacy policy could not be loaded.",
            "தனியுரிமைக் கொள்கையை ஏற்ற முடியவில்லை.",
            "గోప్యతా విధానాన్ని లోడ్ చేయలేకపోయాం.",
            "गोपनीयता नीति लोड नहीं हो सकी।"
        )
    )
}
