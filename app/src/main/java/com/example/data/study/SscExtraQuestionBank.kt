package com.example.data.study

/**
 * High-yield extra board-standard MCQs (EASY / MEDIUM / HARD) and Creative Questions (সৃজনশীল CQ)
 * mapped directly to NCTB Class 9–10 (SSC 2027) chapters.
 */
internal object SscExtraQuestionBank {

    val extraMcqsByChapterId: Map<String, List<StudyMcq>> = mapOf(
        "bn1_c1" to listOf(
            StudyMcq(
                id = "bn1_c1_q2",
                questionEn = "Which character in 'Shubha' is a deaf-and-mute girl?",
                questionBn = "'সুভা' গল্পে নির্বাক কিশোরীর নাম কী?",
                optionsEn = listOf("Shubha", "Kalyani", "Hemanti", "Anupama"),
                optionsBn = listOf("সুভা", "কল্যাণী", "হৈমন্তী", "অনুপমা"),
                correctIndex = 0,
                explanationEn = "The story centers on Shubhashini (Shubha), whose silence speaks through nature.",
                explanationBn = "গল্পের মূল চরিত্র সুভাষিণী (সংক্ষেপে সুভা)।",
                difficulty = McqDifficulty.EASY
            ),
            StudyMcq(
                id = "bn1_c1_q3",
                questionEn = "According to 'Boi Pora', what is the best way to gain true education?",
                questionBn = "'বই পড়া' প্রবন্ধ অনুসারে প্রকৃত শিক্ষা অর্জনের শ্রেষ্ঠ উপায় কোনটি?",
                optionsEn = listOf("Memorizing guidebooks", "Self-motivated reading", "Only exam notes", "Skipping books"),
                optionsBn = listOf("নোট মুখস্থ করা", "স্বশিক্ষিত হওয়ার জন্য বই পড়া", "শুধু সাজেশন পড়া", "পাঠ্যবই বাদ দেওয়া"),
                correctIndex = 1,
                explanationEn = "Pramatha Chowdhury emphasizes joyful, independent reading to become self-educated.",
                explanationBn = "প্রমথ চৌধুরী আনন্দদায়ক ও স্বতঃস্ফূর্ত বই পড়ার মাধ্যমে স্বশিক্ষিত হওয়ার কথা বলেছেন।",
                difficulty = McqDifficulty.EASY
            )
        ),
        "bn1_c2" to listOf(
            StudyMcq(
                id = "bn1_c2_q2",
                questionEn = "What is the main theme of Abdul Hakim's poem 'Bangabani'?",
                questionBn = "আবদুল হাকিমের 'বঙ্গবাণী' কবিতার মূল ভাব কী?",
                optionsEn = listOf("War victory", "Love for mother tongue", "Monsoon rain", "City life"),
                optionsBn = listOf("যুদ্ধজয়", "মাতৃভাষার প্রতি ভালোবাসা", "বর্ষার রূপ", "নগরজীবন"),
                correctIndex = 1,
                explanationEn = "Bangabani expresses deep pride and respect for the Bengali mother tongue.",
                explanationBn = "'বঙ্গবাণী' কবিতায় বাংলা মাতৃভাষার প্রতি গভীর ভালোবাসা ও শ্রদ্ধা প্রকাশ পেয়েছে।",
                difficulty = McqDifficulty.EASY
            )
        ),
        "bn1_c3" to listOf(
            StudyMcq(
                id = "bn1_c3_q1",
                questionEn = "Who is the central brave boy in Selina Hossain's novel 'Kaktarua'?",
                questionBn = "সেলিনা হোসেনের 'কাকতাড়ুয়া' উপন্যাসের কেন্দ্রীয় চরিত্র কে?",
                optionsEn = listOf("Budha", "Shimu", "Rana", "Kamal"),
                optionsBn = listOf("বুধা", "শিমু", "রানা", "কামাল"),
                correctIndex = 0,
                explanationEn = "Budha resists the occupation army with extraordinary courage in 1971.",
                explanationBn = "১৯৭১ সালের মুক্তিযুদ্ধে কিশোর বুধার সাহসী প্রতিরোধ নিয়ে এই উপন্যাস রচিত।",
                difficulty = McqDifficulty.EASY
            ),
            StudyMcq(
                id = "bn1_c3_q2",
                questionEn = "Who wrote the play 'Bahipir'?",
                questionBn = "'বহিপীর' নাটকটির রচয়িতা কে?",
                optionsEn = listOf("Munier Chowdhury", "Syed Waliullah", "Zahir Raihan", "Shawkat Osman"),
                optionsBn = listOf("মুনীর চৌধুরী", "সৈয়দ ওয়ালীউল্লাহ", "জহির রায়হান", "শওকত ওসমান"),
                correctIndex = 1,
                explanationEn = "Syed Waliullah authored the acclaimed social play 'Bahipir'.",
                explanationBn = "কালজয়ী সামাজিক নাটক 'বহিপীর'-এর রচয়িতা সৈয়দ ওয়ালীউল্লাহ।",
                difficulty = McqDifficulty.MEDIUM
            )
        ),
        "bn2_c1" to listOf(
            StudyMcq(
                id = "bn2_c1_q1",
                questionEn = "Break down the sandhi: 'বিদ্যালয়' (Vidyalaya).",
                questionBn = "'বিদ্যালয়' শব্দের সঠিক সন্ধিবিচ্ছেদ কোনটি?",
                optionsEn = listOf("বিদ্য + আলয়", "বিদ্যা + আলয়", "বিদ্যা + লয়", "বিদ + আলয়"),
                optionsBn = listOf("বিদ্য + আলয়", "বিদ্যা + আলয়", "বিদ্যা + লয়", "বিদ + আলয়"),
                correctIndex = 1,
                explanationEn = "আ + আ = আ, so বিদ্যা + আলয় = বিদ্যালয়.",
                explanationBn = "আ + আ = আ সূত্র অনুসারে বিদ্যা + আলয় = বিদ্যালয়।",
                difficulty = McqDifficulty.EASY
            ),
            StudyMcq(
                id = "bn2_c1_q2",
                questionEn = "In which word class are N-tva and S-tva spelling rules primarily applied?",
                questionBn = "ণ-ত্ব ও ষ-ত্ব বিধান মূলত কোন শ্রেণির শব্দে প্রযোজ্য?",
                optionsEn = listOf("Foreign words", "Tatsama (Sanskrit-origin)", "Deshi words", "Slang"),
                optionsBn = listOf("বিদেশি শব্দ", "তৎসম শব্দ", "দেশি শব্দ", "তদ্ভব শব্দ"),
                correctIndex = 1,
                explanationEn = "Both N-tva and S-tva rules govern Sanskrit-origin (Tatsama) Bengali words.",
                explanationBn = "ণ-ত্ব ও ষ-ত্ব বিধান কেবল তৎসম শব্দে প্রযোজ্য হয়।",
                difficulty = McqDifficulty.MEDIUM
            )
        ),
        "bn2_c2" to listOf(
            StudyMcq(
                id = "bn2_c2_q1",
                questionEn = "How many types of Karok (case relations) exist in Bengali grammar?",
                questionBn = "বাংলা ব্যাকরণে কারক কত প্রকার?",
                optionsEn = listOf("4", "5", "6", "7"),
                optionsBn = listOf("৪ প্রকার", "৫ প্রকার", "৬ প্রকার", "৭ প্রকার"),
                correctIndex = 2,
                explanationEn = "Karta, Karma, Karan, Sampradan, Apadan, and Adhikaran (6 types).",
                explanationBn = "কর্তৃ, কর্ম, করণ, সম্প্রদান, অপাদান ও অধিকরণ — মোট ৬ প্রকার।",
                difficulty = McqDifficulty.EASY
            )
        ),
        "en2_c1" to listOf(
            StudyMcq(
                id = "en2_c1_q2",
                questionEn = "Choose the correct verb: 'She ___ already finished her homework.'",
                questionBn = "সঠিক verb নির্বাচন করুন: 'She ___ already finished her homework.'",
                optionsEn = listOf("is", "has", "have", "did"),
                optionsBn = listOf("is", "has", "have", "did"),
                correctIndex = 1,
                explanationEn = "'already' signals Present Perfect tense; singular subject 'She' takes 'has'.",
                explanationBn = "'already' থাকলে Present Perfect হয়; She-এর সাথে has বসে।",
                difficulty = McqDifficulty.EASY
            ),
            StudyMcq(
                id = "en2_c1_q3",
                questionEn = "We look forward to ___ you soon.",
                questionBn = "We look forward to ___ you soon.",
                optionsEn = listOf("meet", "met", "meeting", "meets"),
                optionsBn = listOf("meet", "met", "meeting", "meets"),
                correctIndex = 2,
                explanationEn = "After 'look forward to', always use gerund (V-ing).",
                explanationBn = "'look forward to' phrase-এর পর verb + ing বসে।",
                difficulty = McqDifficulty.MEDIUM
            )
        ),
        "en2_c2" to listOf(
            StudyMcq(
                id = "en2_c2_q1",
                questionEn = "Passive of 'He wrote a letter.' is:",
                questionBn = "'He wrote a letter.' এর সঠিক Passive form কোনটি?",
                optionsEn = listOf(
                    "A letter is written by him.",
                    "A letter was written by him.",
                    "A letter has been written by him.",
                    "A letter had written by him."
                ),
                optionsBn = listOf(
                    "A letter is written by him.",
                    "A letter was written by him.",
                    "A letter has been written by him.",
                    "A letter had written by him."
                ),
                correctIndex = 1,
                explanationEn = "Past Simple passive uses 'was/were + V3'.",
                explanationBn = "Past Simple-এর Passive রূপ: was/were + V3।",
                difficulty = McqDifficulty.EASY
            )
        ),
        "en2_c3" to listOf(
            StudyMcq(
                id = "en2_c3_q1",
                questionEn = "Complete the tag question: 'He seldom tells a lie, ___?'",
                questionBn = "সঠিক Tag Question: 'He seldom tells a lie, ___?'",
                optionsEn = listOf("doesn't he", "does he", "isn't he", "didn't he"),
                optionsBn = listOf("doesn't he", "does he", "isn't he", "didn't he"),
                correctIndex = 1,
                explanationEn = "'seldom' makes the statement negative, so the tag must be positive ('does he').",
                explanationBn = "'seldom' নেতিবাচক অর্থ দেয়, তাই ট্যাগ প্রশ্ন ইতিবাচক (does he) হবে।",
                difficulty = McqDifficulty.HARD
            )
        ),
        "math_c1" to listOf(
            StudyMcq(
                id = "math_c1_q1",
                questionEn = "If set A has 3 elements, how many elements are in its Power Set P(A)?",
                questionBn = "A সেটের উপাদান সংখ্যা ৩টি হলে শক্তি সেট P(A)-এর উপাদান সংখ্যা কত?",
                optionsEn = listOf("3", "6", "8", "9"),
                optionsBn = listOf("৩", "৬", "৮", "৯"),
                correctIndex = 2,
                explanationEn = "n(P(A)) = 2^n = 2³ = 8.",
                explanationBn = "সূত্র n(P(A)) = 2^n = 2³ = ৮।",
                difficulty = McqDifficulty.EASY
            ),
            StudyMcq(
                id = "math_c1_q2",
                questionEn = "Which of the following is an irrational number?",
                questionBn = "নিচের কোনটি অমূলদ সংখ্যা?",
                optionsEn = listOf("√4", "0.25", "√5", "3/7"),
                optionsBn = listOf("√4", "0.25", "√5", "3/7"),
                correctIndex = 2,
                explanationEn = "5 is not a perfect square, so √5 cannot be expressed as p/q.",
                explanationBn = "৫ পূর্ণবর্গ নয়, তাই √5 একটি অমূলদ সংখ্যা।",
                difficulty = McqDifficulty.EASY
            )
        ),
        "math_c2" to listOf(
            StudyMcq(
                id = "math_c2_q1",
                questionEn = "If a + b = 5 and ab = 6, what is a² + b²?",
                questionBn = "a + b = 5 এবং ab = 6 হলে a² + b² এর মান কত?",
                optionsEn = listOf("11", "13", "19", "25"),
                optionsBn = listOf("১১", "১৩", "১৯", "২৫"),
                correctIndex = 1,
                explanationEn = "a² + b² = (a+b)² − 2ab = 25 − 12 = 13.",
                explanationBn = "a² + b² = (a+b)² − 2ab = ২৫ − ১২ = ১৩।",
                difficulty = McqDifficulty.MEDIUM
            ),
            StudyMcq(
                id = "math_c2_q2",
                questionEn = "What is the value of log₂(8)?",
                questionBn = "log₂(8) এর মান কত?",
                optionsEn = listOf("2", "3", "4", "8"),
                optionsBn = listOf("২", "৩", "৪", "৮"),
                correctIndex = 1,
                explanationEn = "Since 2³ = 8, log₂(8) = 3.",
                explanationBn = "যেহেতু 2³ = 8, তাই log₂(8) = ৩।",
                difficulty = McqDifficulty.EASY
            )
        ),
        "math_c3" to listOf(
            StudyMcq(
                id = "math_c3_q2",
                questionEn = "What is the value of sin²45° + cos²45°?",
                questionBn = "sin²45° + cos²45° এর মান কত?",
                optionsEn = listOf("0", "1/2", "1", "2"),
                optionsBn = listOf("০", "১/২", "১", "২"),
                correctIndex = 2,
                explanationEn = "By fundamental identity, sin²θ + cos²θ = 1 for every angle θ.",
                explanationBn = "ত্রিকোণমিতিক অভেদ অনুসারে sin²θ + cos²θ = ১।",
                difficulty = McqDifficulty.EASY
            ),
            StudyMcq(
                id = "math_c3_q3",
                questionEn = "A 10 m pole casts a 10 m shadow. What is the sun's angle of elevation?",
                questionBn = "১০ মি. খুঁটির ছায়া ১০ মি. হলে সূর্যের উন্নতি কোণ কত?",
                optionsEn = listOf("30°", "45°", "60°", "90°"),
                optionsBn = listOf("৩০°", "৪৫°", "৬০°", "৯০°"),
                correctIndex = 1,
                explanationEn = "tanθ = 10/10 = 1 ⇒ θ = 45°.",
                explanationBn = "tanθ = লম্ব/ভূমি = ১০/১০ = ১ ⇒ θ = ৪৫°।",
                difficulty = McqDifficulty.HARD
            )
        ),
        "math_c4" to listOf(
            StudyMcq(
                id = "math_c4_q1",
                questionEn = "Find the 5th term of the AP: 2, 5, 8, 11, ...",
                questionBn = "সমান্তর ধারা 2, 5, 8, 11, ... এর ৫ম পদ কত?",
                optionsEn = listOf("12", "13", "14", "15"),
                optionsBn = listOf("১২", "১৩", "১৪", "১৫"),
                correctIndex = 2,
                explanationEn = "a = 2, d = 3 ⇒ T₅ = 2 + (5−1)×3 = 14.",
                explanationBn = "a = ২, d = ৩ ⇒ T₅ = ২ + ৪×৩ = ১৪।",
                difficulty = McqDifficulty.MEDIUM
            )
        ),
        "ict_c1" to listOf(
            StudyMcq(
                id = "ict_c1_q1",
                questionEn = "Which software protects a computer from viruses and malware?",
                questionBn = "কোন সফটওয়্যার কম্পিউটারকে ভাইরাস থেকে রক্ষা করে?",
                optionsEn = listOf("Spreadsheet", "Antivirus", "Browser", "Media player"),
                optionsBn = listOf("স্প্রেডশিট", "অ্যান্টিভাইরাস", "ব্রাউজার", "মিডিয়া প্লেয়ার"),
                correctIndex = 1,
                explanationEn = "Antivirus programs detect, quarantine, and remove malicious software.",
                explanationBn = "অ্যান্টিভাইরাস ম্যালওয়্যার ও ভাইরাস শনাক্ত করে কম্পিউটার সুরক্ষিত রাখে।",
                difficulty = McqDifficulty.EASY
            )
        ),
        "ict_c2" to listOf(
            StudyMcq(
                id = "ict_c2_q2",
                questionEn = "In a database table, what is a single row called?",
                questionBn = "ডেটাবেজ টেবিলের প্রতিটি সারিকে কী বলা হয়?",
                optionsEn = listOf("Field", "Record", "Cell", "Formula"),
                optionsBn = listOf("ফিল্ড", "রেকর্ড", "সেল", "ফর্মুলা"),
                correctIndex = 1,
                explanationEn = "Rows are Records; columns are Fields.",
                explanationBn = "সারিকে রেকর্ড (Record) এবং কলামকে ফিল্ড (Field) বলা হয়।",
                difficulty = McqDifficulty.MEDIUM
            )
        ),
        "bgs_c1" to listOf(
            StudyMcq(
                id = "bgs_c1_q1",
                questionEn = "In which year was the historic Six-Point Demand declared?",
                questionBn = "ঐতিহাসিক ছয় দফা কর্মসূচি কত সালে ঘোষণা করা হয়?",
                optionsEn = listOf("1952", "1954", "1966", "1969"),
                optionsBn = listOf("১৯৫২", "১৯৫৪", "১৯৬৬", "১৯৬৯"),
                correctIndex = 2,
                explanationEn = "The Six-Point Demand was presented in 1966 as the charter of freedom.",
                explanationBn = "১৯৬৬ সালে বাঙালির মুক্তির সনদ ছয় দফা ঘোষণা করা হয়।",
                difficulty = McqDifficulty.EASY
            )
        ),
        "bgs_c2" to listOf(
            StudyMcq(
                id = "bgs_c2_q1",
                questionEn = "What type of climate does Bangladesh experience?",
                questionBn = "বাংলাদেশের জলবায়ু কোন ধরনের?",
                optionsEn = listOf("Desert", "Tropical Monsoon", "Tundra", "Mediterranean"),
                optionsBn = listOf("মরু", "ক্রান্তীয় মৌসুমি", "তুন্দ্রা", "ভূমধ্যসাগরীয়"),
                correctIndex = 1,
                explanationEn = "Bangladesh has a warm, humid tropical monsoon climate.",
                explanationBn = "বাংলাদেশ ক্রান্তীয় মৌসুমি জলবায়ুর দেশ।",
                difficulty = McqDifficulty.EASY
            )
        ),
        "phy_c1" to listOf(
            StudyMcq(
                id = "phy_c1_q2",
                questionEn = "Which of the following is a vector quantity?",
                questionBn = "নিচের কোনটি ভেক্টর রাশি?",
                optionsEn = listOf("Speed", "Mass", "Velocity", "Time"),
                optionsBn = listOf("দ্রুতি", "ভর", "বেগ", "সময়"),
                correctIndex = 2,
                explanationEn = "Velocity requires both magnitude and direction.",
                explanationBn = "বেগের মান ও দিক উভয়ই থাকায় এটি ভেক্টর রাশি।",
                difficulty = McqDifficulty.EASY
            ),
            StudyMcq(
                id = "phy_c1_q3",
                questionEn = "A 2 kg object accelerates at 4 m/s². What net force acts on it?",
                questionBn = "২ কেজি ভরের বস্তুতে ৪ m/s² ত্বরণ সৃষ্টি করতে কত বল লাগবে?",
                optionsEn = listOf("2 N", "4 N", "6 N", "8 N"),
                optionsBn = listOf("২ N", "৪ N", "৬ N", "৮ N"),
                correctIndex = 3,
                explanationEn = "F = m × a = 2 × 4 = 8 N.",
                explanationBn = "F = ma = ২ × ৪ = ৮ নিউটন।",
                difficulty = McqDifficulty.MEDIUM
            )
        ),
        "phy_c2" to listOf(
            StudyMcq(
                id = "phy_c2_q1",
                questionEn = "If velocity doubles, what happens to kinetic energy?",
                questionBn = "কোনো বস্তুর বেগ দ্বিগুণ করলে গতিশক্তি কতগুণ হবে?",
                optionsEn = listOf("Halves", "Doubles", "Triples", "Quadruples"),
                optionsBn = listOf("অর্ধেক", "দ্বিগুণ", "তিনগুণ", "চারগুণ"),
                correctIndex = 3,
                explanationEn = "KE = ½mv²; when v becomes 2v, (2v)² = 4v², so KE quadruples.",
                explanationBn = "E_k = ½mv²; বেগ দ্বিগুণ হলে (2v)² = 4v², অর্থাৎ ৪ গুণ হয়।",
                difficulty = McqDifficulty.HARD
            )
        ),
        "phy_c3" to listOf(
            StudyMcq(
                id = "phy_c3_q1",
                questionEn = "Two 6 Ω resistors connected in parallel have an equivalent resistance of:",
                questionBn = "দুটি ৬ ওহম রোধ সমান্তরালে যুক্ত করলে তুল্য রোধ কত হবে?",
                optionsEn = listOf("12 Ω", "6 Ω", "3 Ω", "1.5 Ω"),
                optionsBn = listOf("১২ Ω", "৬ Ω", "৩ Ω", "১.৫ Ω"),
                correctIndex = 2,
                explanationEn = "1/R_p = 1/6 + 1/6 = 2/6 = 1/3 ⇒ R_p = 3 Ω.",
                explanationBn = "1/R_p = 1/6 + 1/6 = 2/6 ⇒ R_p = ৩ Ω।",
                difficulty = McqDifficulty.MEDIUM
            ),
            StudyMcq(
                id = "phy_c3_q2",
                questionEn = "According to Ohm's Law, if V = 12 V and R = 4 Ω, current I is:",
                questionBn = "ওহমের সূত্র অনুসারে V = 12 V এবং R = 4 Ω হলে প্রবাহ I কত?",
                optionsEn = listOf("2 A", "3 A", "4 A", "48 A"),
                optionsBn = listOf("২ A", "৩ A", "৪ A", "৪৮ A"),
                correctIndex = 1,
                explanationEn = "I = V / R = 12 / 4 = 3 A.",
                explanationBn = "I = V / R = ১২ / ৪ = ৩ অ্যাম্পিয়ার।",
                difficulty = McqDifficulty.EASY
            )
        ),
        "chem_c1" to listOf(
            StudyMcq(
                id = "chem_c1_q1",
                questionEn = "Maximum number of electrons in the 3rd shell (M-shell, n=3) is:",
                questionBn = "তৃতীয় শক্তিস্তরে (n = 3) সর্বোচ্চ কতটি ইলেকট্রন থাকতে পারে?",
                optionsEn = listOf("8", "10", "18", "32"),
                optionsBn = listOf("৮", "১০", "১৮", "৩২"),
                correctIndex = 2,
                explanationEn = "Using 2n²: 2 × 3² = 2 × 9 = 18 electrons.",
                explanationBn = "2n² সূত্র অনুসারে 2 × 3² = ১৮টি।",
                difficulty = McqDifficulty.EASY
            )
        ),
        "chem_c2" to listOf(
            StudyMcq(
                id = "chem_c2_q2",
                questionEn = "Which bond forms by electron sharing between two non-metals?",
                questionBn = "দুটি অধাতুর মধ্যে ইলেকট্রন শেয়ারের মাধ্যমে কোন বন্ধন গঠিত হয়?",
                optionsEn = listOf("Ionic", "Covalent", "Metallic", "Hydrogen"),
                optionsBn = listOf("আয়নিক", "সমযোজী", "ধাতব", "হাইড্রোজেন"),
                correctIndex = 1,
                explanationEn = "Non-metals share valence electrons to form covalent bonds (e.g., H₂O, CO₂).",
                explanationBn = "অধাতুসমূহ ইলেকট্রন শেয়ার করে সমযোজী বন্ধন গঠন করে।",
                difficulty = McqDifficulty.MEDIUM
            )
        ),
        "bio_c1" to listOf(
            StudyMcq(
                id = "bio_c1_q1",
                questionEn = "Which organelle is called the 'powerhouse of the cell'?",
                questionBn = "কোন অঙ্গাণুকে কোষের শক্তিঘর বলা হয়?",
                optionsEn = listOf("Nucleus", "Ribosome", "Mitochondria", "Golgi body"),
                optionsBn = listOf("নিউক্লিয়াস", "রাইবোসোম", "মাইটোকন্ড্রিয়া", "গলজি বস্তু"),
                correctIndex = 2,
                explanationEn = "Mitochondria generate most of the cell's ATP via respiration.",
                explanationBn = "মাইটোকন্ড্রিয়ায় শ্বসনের মাধ্যমে ATP শক্তি উৎপন্ন হয়।",
                difficulty = McqDifficulty.EASY
            )
        ),
        "bio_c2" to listOf(
            StudyMcq(
                id = "bio_c2_q1",
                questionEn = "How many chromosomes are normally found in a human body cell?",
                questionBn = "মানুষের দেহকোষে সাধারণত কয়টি ক্রোমোজোম থাকে?",
                optionsEn = listOf("23", "44", "46", "48"),
                optionsBn = listOf("২৩টি", "৪৪টি", "৪৬টি", "৪৮টি"),
                correctIndex = 2,
                explanationEn = "46 chromosomes (23 pairs: 22 pairs autosomes + 1 pair sex chromosomes).",
                explanationBn = "মানবদেহে ৪৬টি (২৩ জোড়া) ক্রোমোজোম থাকে।",
                difficulty = McqDifficulty.EASY
            )
        ),
        "hmath_c1" to listOf(
            StudyMcq(
                id = "hmath_c1_q1",
                questionEn = "If two lines are perpendicular and m₁ = 2, what is m₂?",
                questionBn = "দুটি রেখা পরস্পর লম্ব এবং m₁ = 2 হলে m₂ কত?",
                optionsEn = listOf("2", "−2", "1/2", "−1/2"),
                optionsBn = listOf("২", "−২", "১/২", "−১/২"),
                correctIndex = 3,
                explanationEn = "For perpendicular lines, m₁ · m₂ = −1 ⇒ m₂ = −1/2.",
                explanationBn = "লম্ব রেখাদ্বয়ের ক্ষেত্রে m₁ · m₂ = −1 ⇒ m₂ = −1/2।",
                difficulty = McqDifficulty.HARD
            )
        ),
        "hmath_c2" to listOf(
            StudyMcq(
                id = "hmath_c2_q1",
                questionEn = "What is the probability of getting a head when tossing a fair coin?",
                questionBn = "একটি নিরপেক্ষ মুদ্রা একবার নিক্ষেপ করলে হেড আসার সম্ভাবনা কত?",
                optionsEn = listOf("0", "1/4", "1/2", "1"),
                optionsBn = listOf("০", "১/৪", "১/২", "১"),
                correctIndex = 2,
                explanationEn = "1 favorable outcome out of 2 total outcomes = 1/2.",
                explanationBn = "অনুকূল ফলাফল ১, মোট ফলাফল ২; তাই সম্ভাবনা ১/২।",
                difficulty = McqDifficulty.EASY
            )
        ),
        "acc_c2" to listOf(
            StudyMcq(
                id = "acc_c2_q1",
                questionEn = "Gross Profit equals:",
                questionBn = "মোট মুনাফা (Gross Profit) = ?",
                optionsEn = listOf(
                    "Net Sales − COGS",
                    "Assets − Liabilities",
                    "Income + Expense",
                    "Purchases − Sales"
                ),
                optionsBn = listOf(
                    "নিট বিক্রয় − বিক্রীত পণ্যের ব্যয়",
                    "সম্পদ − দায়",
                    "আয় + ব্যয়",
                    "ক্রয় − বিক্রয়"
                ),
                correctIndex = 0,
                explanationEn = "Gross Profit = Net Sales minus Cost of Goods Sold (COGS).",
                explanationBn = "মোট মুনাফা = নিট বিক্রয় − বিক্রীত পণ্যের ব্যয়।",
                difficulty = McqDifficulty.MEDIUM
            )
        ),
        "fin_c1" to listOf(
            StudyMcq(
                id = "fin_c1_q1",
                questionEn = "At 10% annual interest, what is the FV of ৳1,000 after 1 year?",
                questionBn = "১০% সুদে ১,০০০ টাকার ১ বছর পর ভবিষ্যৎ মূল্য কত?",
                optionsEn = listOf("৳1,010", "৳1,100", "৳1,200", "৳900"),
                optionsBn = listOf("১,০১০ টাকা", "১,১০০ টাকা", "১,২০০ টাকা", "৯০০ টাকা"),
                correctIndex = 1,
                explanationEn = "FV = 1000 × (1 + 0.10)^1 = ৳1,100.",
                explanationBn = "FV = ১০০০ × (১ + ০.১০) = ১,১০০ টাকা।",
                difficulty = McqDifficulty.EASY
            )
        ),
        "bus_c1" to listOf(
            StudyMcq(
                id = "bus_c1_q1",
                questionEn = "Which business form has the simplest formation process?",
                questionBn = "কোন ব্যবসায় গঠন করা সবচেয়ে সহজ?",
                optionsEn = listOf("Sole Proprietorship", "Public Ltd Co.", "State Enterprise", "Cooperative"),
                optionsBn = listOf("একমালিকানা ব্যবসায়", "পাবলিক লি. কোম্পানি", "রাষ্ট্রীয় ব্যবসায়", "সমবায় সমিতি"),
                correctIndex = 0,
                explanationEn = "A sole proprietorship needs minimal legal steps and one owner.",
                explanationBn = "একমালিকানা ব্যবসায় একজন মালিক ও সহজ আইনি প্রক্রিয়ায় শুরু করা যায়।",
                difficulty = McqDifficulty.EASY
            )
        ),
        "hist_c1" to listOf(
            StudyMcq(
                id = "hist_c1_q1",
                questionEn = "Which Bengal dynasty built Somapura Mahavihara (Paharpur)?",
                questionBn = "পাহাড়পুরের সোমপুর মহাবিহার কোন রাজবংশের আমলে নির্মিত?",
                optionsEn = listOf("Sena", "Pala", "Mughal", "Gupta"),
                optionsBn = listOf("সেন", "পাল", "মুঘল", "গুপ্ত"),
                correctIndex = 1,
                explanationEn = "King Dharmapala of the Pala dynasty established Somapura Mahavihara.",
                explanationBn = "পাল বংশের রাজা ধর্মপাল সোমপুর মহাবিহার নির্মাণ করেন।",
                difficulty = McqDifficulty.MEDIUM
            )
        ),
        "geo_c1" to listOf(
            StudyMcq(
                id = "geo_c1_q1",
                questionEn = "1 degree of longitude difference causes how much time difference?",
                questionBn = "১° দ্রাঘিমার পার্থক্যে সময়ের পার্থক্য কত?",
                optionsEn = listOf("1 min", "4 min", "15 min", "60 min"),
                optionsBn = listOf("১ মিনিট", "৪ মিনিট", "১৫ মিনিট", "৬০ মিনিট"),
                correctIndex = 1,
                explanationEn = "Earth rotates 360° in 24 hours (1440 min) → 1440/360 = 4 min per degree.",
                explanationBn = "পৃথিবী ৩৬০° ঘুরতে ২৪ ঘণ্টা নেয়, তাই ১° = ৪ মিনিট।",
                difficulty = McqDifficulty.EASY
            )
        ),
        "econ_c1" to listOf(
            StudyMcq(
                id = "econ_c1_q1",
                questionEn = "According to the Law of Demand, when price rises (ceteris paribus):",
                questionBn = "চাহিদা বিধি অনুসারে দাম বাড়লে চাহিদার পরিমাণ কী হয়?",
                optionsEn = listOf("Rises", "Falls", "Doubles", "Stays infinite"),
                optionsBn = listOf("বাড়ে", "কমে", "দ্বিগুণ হয়", "অসীম হয়"),
                correctIndex = 1,
                explanationEn = "Price and quantity demanded move inversely when other factors stay constant.",
                explanationBn = "অন্যান্য অবস্থা স্থির থাকলে দাম ও চাহিদার বিপরীত সম্পর্ক থাকে।",
                difficulty = McqDifficulty.EASY
            )
        ),
        "civ_c1" to listOf(
            StudyMcq(
                id = "civ_c1_q1",
                questionEn = "Which is the MOST essential element distinguishing a state?",
                questionBn = "রাষ্ট্রের সবচেয়ে গুরুত্বপূর্ণ ও মৌলিক উপাদান কোনটি?",
                optionsEn = listOf("Population", "Territory", "Government", "Sovereignty"),
                optionsBn = listOf("জনসমষ্টি", "ভূখণ্ড", "সরকার", "সার্বভৌমত্ব"),
                correctIndex = 3,
                explanationEn = "Sovereignty represents supreme authority within the state.",
                explanationBn = "সার্বভৌমত্ব রাষ্ট্রকে চূড়ান্ত ও স্বাধীন ক্ষমতা প্রদান করে।",
                difficulty = McqDifficulty.MEDIUM
            )
        ),
        "gsci_c1" to listOf(
            StudyMcq(
                id = "gsci_c1_q1",
                questionEn = "What is the pH value of pure neutral water?",
                questionBn = "বিশুদ্ধ নিরপেক্ষ পানির pH মান কত?",
                optionsEn = listOf("3", "5", "7", "9"),
                optionsBn = listOf("৩", "৫", "৭", "৯"),
                correctIndex = 2,
                explanationEn = "pH 7 is neutral; below 7 is acidic and above 7 is basic.",
                explanationBn = "pH = ৭ নিরপেক্ষ; ৭-এর কম অম্লীয়, বেশি ক্ষারীয়।",
                difficulty = McqDifficulty.EASY
            )
        )
    )

    val creativeQuestionsByChapterId: Map<String, List<CreativeQuestion>> = mapOf(
        "phy_c1" to listOf(
            CreativeQuestion(
                id = "phy_c1_cq1",
                stemEn = "A car of mass 1,000 kg starts from rest and reaches 20 m/s in 10 seconds on a straight road.",
                stemBn = "১,০০০ কেজি ভরের একটি গাড়ি স্থির অবস্থান থেকে যাত্রা করে ১০ সেকেন্ডে ২০ m/s বেগ অর্জন করে।",
                qAEn = "What is acceleration?",
                qABn = "ত্বরণ কাকে বলে?",
                qBEn = "Why is momentum a vector quantity?",
                qBBn = "ভরবেগ কেন ভেক্টর রাশি?",
                qCEn = "Find the distance traveled in those 10 seconds.",
                qCBn = "প্রথম ১০ সেকেন্ডে গাড়ির অতিক্রান্ত দূরত্ব নির্ণয় করো।",
                qDEn = "Calculate the net force required and analyze if doubling mass halves acceleration.",
                qDBn = "প্রযুক্ত বল নির্ণয় করো এবং ভর দ্বিগুণ হলে ত্বরণের পরিবর্তন বিশ্লেষণ করো।",
                hintEn = "a = (v−u)/t = 2 m/s² → s = ut + ½at² = 100 m → F = ma = 2,000 N. Doubling mass halves a for same F.",
                hintBn = "a = (২০−০)/১০ = ২ m/s² → s = ½×২×১০² = ১০০ মি. → F = ১০০০×২ = ২,০০০ N।"
            )
        ),
        "math_c3" to listOf(
            CreativeQuestion(
                id = "math_c3_cq1",
                stemEn = "A vertical tower stands on flat ground. From a point 30 m away, the top has an angle of elevation of 60°.",
                stemBn = "একটি সমতল ভূমির ওপর একটি টাওয়ার দাঁড়িয়ে আছে। ভূমি থেকে ৩০ মিটার দূরে একটি বিন্দু থেকে শীর্ষের উন্নতি কোণ ৬০°।",
                qAEn = "Define angle of elevation.",
                qABn = "উন্নতি কোণ কী?",
                qBEn = "Draw a labeled right-triangle diagram representing the situation.",
                qBBn = "তথ্য অনুসারে একটি চিহ্নিত সমকোণী ত্রিভুজের চিত্র আঁকো।",
                qCEn = "Find the height of the tower.",
                qCBn = "টাওয়ারটির উচ্চতা নির্ণয় করো।",
                qDEn = "At what distance would the elevation angle become 30°?",
                qDBn = "কত দূরে সরে গেলে উন্নতি কোণ ৩০° হবে?",
                hintEn = "h = 30 × tan60° = 30√3 ≈ 51.96 m. For 30°: d = h / tan30° = 30√3 × √3 = 90 m.",
                hintBn = "h = ৩০×√3 ≈ ৫১.৯৬ মি.। ৩০° কোণের জন্য দূরত্ব d = h/tan30° = ৯০ মি.।"
            )
        ),
        "chem_c2" to listOf(
            CreativeQuestion(
                id = "chem_c2_cq1",
                stemEn = "Sodium (Na, atomic no. 11) reacts with Chlorine (Cl, atomic no. 17) to form table salt (NaCl).",
                stemBn = "সোডিয়াম (Na, ১১) ও ক্লোরিন (Cl, ১৭) বিক্রিয়া করে খাবার লবণ (NaCl) গঠন করে।",
                qAEn = "What is valence electron?",
                qABn = "যোজ্যতা ইলেকট্রন কী?",
                qBEn = "Why does NaCl conduct electricity in molten or aqueous state?",
                qBBn = "গলিত বা জলীয় অবস্থায় NaCl কেন তড়িৎ পরিবহন করে?",
                qCEn = "Explain the bond formation in NaCl using electron configurations.",
                qCBn = "ইলেকট্রন বিন্যাসের সাহায্যে NaCl-এর বন্ধন গঠন ব্যাখ্যা করো।",
                qDEn = "Calculate the number of moles in 117 g of NaCl (M = 58.5 g/mol).",
                qDBn = "১১৭ গ্রাম NaCl-এ কত মোল অণু আছে তা নির্ণয় করো।",
                hintEn = "Na (2,8,1) transfers 1 e⁻ to Cl (2,8,7) → ionic bond. n = 117 / 58.5 = 2 moles.",
                hintBn = "Na ১টি ইলেকট্রন Cl-কে দান করে আয়নিক বন্ধন গঠিত হয়। n = ১১৭ / ৫৮.৫ = ২ মোল।"
            )
        ),
        "acc_c1" to listOf(
            CreativeQuestion(
                id = "acc_c1_cq1",
                stemEn = "Rafiq started a business with ৳100,000 cash and bought furniture worth ৳25,000 on credit.",
                stemBn = "রফিক ১,০০,০০০ টাকা নগদ নিয়ে ব্যবসায় শুরু করেন এবং বাকিতে ২৫,০০০ টাকার আসবাবপত্র ক্রয় করেন।",
                qAEn = "Write the extended accounting equation.",
                qABn = "বর্ধিত হিসাব সমীকরণটি লেখো।",
                qBEn = "Explain why every transaction affects two sides.",
                qBBn = "প্রতিটি লেনদেন কেন দুটি পক্ষকে প্রভাবিত করে?",
                qCEn = "Show the effect of these two events on A = L + E.",
                qCBn = "উক্ত লেনদেন দুটির প্রভাব A = L + E সমীকরণে দেখাও।",
                qDEn = "Compute total Assets, Liabilities, and Owner's Equity at the end.",
                qDBn = "শেষে মোট সম্পদ, দায় ও মালিকানাস্বত্ব নির্ণয় করো।",
                hintEn = "Assets = 100,000 (Cash) + 25,000 (Furniture) = ৳125,000; L = ৳25,000; E = ৳100,000.",
                hintBn = "সম্পদ = ১,২৫,০০০; দায় = ২৫,০০০; মালিকানাস্বত্ব = ১,০০,০০০ টাকা।"
            )
        )
    )
}
