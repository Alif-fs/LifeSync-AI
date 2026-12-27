package com.example.data.study

/**
 * Rich board-tagged MCQ and Creative Question (CQ) bank mapped directly to
 * Bangladesh NCTB Class 9–10 chapters for SSC 2027 preparation.
 *
 * Board tags denote recurring board-exam topic patterns and reference styles
 * across the 9 general education boards (2020–2026 trends).
 */
internal object SscBoardQuestionBank {

    val boardMcqsByChapterId: Map<String, List<StudyMcq>> = mapOf(
        // ---------------- PHYSICS ----------------
        "phy_c1" to listOf(
            StudyMcq(
                id = "phy_c1_b1",
                questionEn = "If an object starts from rest and accelerates uniformly at 4 m/s² for 5 s, what distance does it cover?",
                questionBn = "স্থির অবস্থান থেকে কোনো বস্তু ৪ m/s² সমত্বরণে ৫ সেকেন্ড চললে কত দূরত্ব অতিক্রম করবে?",
                optionsEn = listOf("20 m", "40 m", "50 m", "100 m"),
                optionsBn = listOf("২০ মি.", "৪০ মি.", "৫০ মি.", "১০০ মি."),
                correctIndex = 2,
                explanationEn = "s = ut + ½at² = 0 + ½ × 4 × 25 = 50 m.",
                explanationBn = "s = ut + ½at² = 0 + ½ × 4 × 25 = ৫০ মিটার।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.DHAKA,
                boardYear = 2025,
                isHighYield = true,
                detailedNoteEn = "Board shortcut: When u = 0, distance is directly proportional to t² (s = ½at²).",
                detailedNoteBn = "বোর্ড শর্টকাট: আদিবেগ u = 0 হলে দূরত্ব সময়ের বর্গের সমানুপাতিক (s = ½at²)। একক সর্বদা m/s² ও সেকেন্ডে রাখবে।"
            ),
            StudyMcq(
                id = "phy_c1_b2",
                questionEn = "What is the slope of a velocity–time (v–t) graph?",
                questionBn = "বেগ–সময় (v–t) লেখচিত্রের ঢাল কী নির্দেশ করে?",
                optionsEn = listOf("Displacement", "Speed", "Acceleration", "Momentum"),
                optionsBn = listOf("সরণ", "দ্রুতি", "ত্বরণ", "ভরবেগ"),
                correctIndex = 2,
                explanationEn = "Slope = Δv / Δt, which defines acceleration.",
                explanationBn = "ঢাল = Δv / Δt, যা ত্বরণের সংজ্ঞা।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.RAJSHAHI,
                boardYear = 2024,
                isHighYield = true,
                detailedNoteEn = "Trap: Slope of v–t = acceleration, whereas area under v–t graph = displacement!",
                detailedNoteBn = "সতর্কতা: v–t লেখের ঢাল = ত্বরণ, কিন্তু লেখচিত্রের নিচের ক্ষেত্রফল = সরণ! পরীক্ষায় এ দুটো প্রায়ই গুলিয়ে ফেলে।"
            ),
            StudyMcq(
                id = "phy_c1_b3",
                questionEn = "A stone is thrown straight up at 19.6 m/s. How long does it take to reach maximum height? (g = 9.8 m/s²)",
                questionBn = "১৯.৬ m/s বেগে খাড়া উপরের দিকে একটি পাথর ছুঁড়লে সর্বোচ্চ উচ্চতায় উঠতে কত সময় লাগবে?",
                optionsEn = listOf("1 s", "2 s", "4 s", "9.8 s"),
                optionsBn = listOf("১ সে.", "২ সে.", "৪ সে.", "৯.৮ সে."),
                correctIndex = 1,
                explanationEn = "At max height v = 0, so t = u/g = 19.6 / 9.8 = 2 s.",
                explanationBn = "সর্বোচ্চ উচ্চতায় v = 0, তাই t = u/g = 19.6 / 9.8 = ২ সেকেন্ড।",
                difficulty = McqDifficulty.MEDIUM,
                board = EducationBoard.CHATTOGRAM,
                boardYear = 2025,
                isHighYield = true,
                detailedNoteEn = "Total flight time is 2 × t = 4 s. Never forget to double when asked for return time!",
                detailedNoteBn = "মোট বিচরণকাল = 2u/g = ৪ সেকেন্ড। প্রশ্ন 'ফিরে আসতে সময়' চাইলে ২ দিয়ে গুণ করতে ভুলবে না।"
            )
        ),
        "phy_c2" to listOf(
            StudyMcq(
                id = "phy_c2_b1",
                questionEn = "Which quantity is always conserved during an elastic collision without external force?",
                questionBn = "বাহ্যিক বল না থাকলে স্থিতিস্থাপক সংঘর্ষে নিচের কোনটি সর্বদা সংরক্ষিত থাকে?",
                optionsEn = listOf("Velocity", "Momentum & Kinetic Energy", "Force", "Acceleration"),
                optionsBn = listOf("বেগ", "ভরবেগ ও গতিশক্তি", "বল", "ত্বরণ"),
                correctIndex = 1,
                explanationEn = "In elastic collisions, both linear momentum and total kinetic energy remain constant.",
                explanationBn = "স্থিতিস্থাপক সংঘর্ষে মোট ভরবেগ ও মোট গতিশক্তি উভয়ই সংরক্ষিত থাকে।",
                difficulty = McqDifficulty.MEDIUM,
                board = EducationBoard.CUMILLA,
                boardYear = 2024,
                isHighYield = true,
                detailedNoteEn = "In inelastic collisions, momentum is conserved, but kinetic energy is partially converted into heat/sound.",
                detailedNoteBn = "অস্থিতিস্থাপক সংঘর্ষে ভরবেগ সংরক্ষিত থাকে, কিন্তু গতিশক্তির কিছু অংশ তাপ ও শব্দে রূপান্তরিত হয়।"
            ),
            StudyMcq(
                id = "phy_c2_b2",
                questionEn = "A 2 kg mass moves at 10 m/s. What is its kinetic energy?",
                questionBn = "২ কেজি ভরের একটি বস্তু ১০ m/s বেগে চললে গতিশক্তি কত?",
                optionsEn = listOf("20 J", "50 J", "100 J", "200 J"),
                optionsBn = listOf("২০ J", "৫০ J", "১০০ J", "২০০ J"),
                correctIndex = 2,
                explanationEn = "Ek = ½mv² = ½ × 2 × 10² = 100 J.",
                explanationBn = "Ek = ½mv² = ½ × 2 × 100 = ১০০ জুল।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.SYLHET,
                boardYear = 2025,
                isHighYield = true,
                detailedNoteEn = "If velocity doubles, kinetic energy increases 4× (quadruples). Favorite board MCQ trap!",
                detailedNoteBn = "বেগ দ্বিগুণ হলে গতিশক্তি ৪ গুণ হয়। বোর্ড MCQ-তে এই অনুপাত প্রশ্ন প্রায়ই আসে।"
            ),
            StudyMcq(
                id = "phy_c2_b3",
                questionEn = "1 kilowatt-hour (1 kWh) equals how many Joules?",
                questionBn = "১ কিলোওয়াট-ঘণ্টা (1 kWh) সমান কত জুল?",
                optionsEn = listOf("3.6 × 10⁴ J", "3.6 × 10⁵ J", "3.6 × 10⁶ J", "1000 J"),
                optionsBn = listOf("3.6 × 10⁴ J", "3.6 × 10⁵ J", "3.6 × 10⁶ J", "১০০০ J"),
                correctIndex = 2,
                explanationEn = "1000 W × 3600 s = 3,600,000 J = 3.6 × 10⁶ J.",
                explanationBn = "১০০০ ওয়াট × ৩৬০০ সেকেন্ড = ৩৬,০০,০০০ J = 3.6 × 10⁶ জুল।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.JASHORE,
                boardYear = 2024,
                isHighYield = true,
                detailedNoteEn = "1 kWh is called 1 'Board of Trade' unit on electricity bills.",
                detailedNoteBn = "বিদ্যুৎ বিলের ১ ইউনিট মানেই ১ কিলোওয়াট-ঘণ্টা বা ৩.৬ মেগাজুল।"
            )
        ),
        "phy_c3" to listOf(
            StudyMcq(
                id = "phy_c3_b1",
                questionEn = "Three resistors of 6 Ω each are connected in parallel. What is their equivalent resistance?",
                questionBn = "৬ Ω মানের ৩টি রোধ সমান্তরালে যুক্ত করলে তুল্য রোধ কত হবে?",
                optionsEn = listOf("2 Ω", "3 Ω", "6 Ω", "18 Ω"),
                optionsBn = listOf("২ Ω", "৩ Ω", "৬ Ω", "১৮ Ω"),
                correctIndex = 0,
                explanationEn = "1/Rp = 1/6 + 1/6 + 1/6 = 3/6 → Rp = 2 Ω.",
                explanationBn = "সমান মানের nটি রোধ সমান্তরালে থাকলে Rp = R/n = 6/3 = ২ Ω।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.DHAKA,
                boardYear = 2024,
                isHighYield = true,
                detailedNoteEn = "Fast formula: n identical resistors in parallel give R/n; in series give nR.",
                detailedNoteBn = "দ্রুত সূত্র: সমান রোধ সমান্তরালে Rp = R/n এবং শ্রেণিতে Rs = nR।"
            ),
            StudyMcq(
                id = "phy_c3_b2",
                questionEn = "If the length of a wire is doubled keeping material & temperature same, its resistance becomes:",
                questionBn = "তাপমাত্রা ও উপাদান অপরিবর্তিত রেখে কোনো তারের দৈর্ঘ্য দ্বিগুণ করলে রোধ কত হবে?",
                optionsEn = listOf("Half", "Same", "Double", "Four times"),
                optionsBn = listOf("অর্ধেক", "সমান", "দ্বিগুণ", "চারগুণ"),
                correctIndex = 2,
                explanationEn = "R = ρL/A, so R ∝ L when A is constant.",
                explanationBn = "R = ρL/A সূত্রানুসারে ক্ষেত্রফল স্থির থাকলে রোধ দৈর্ঘ্যের সমানুপাতিক।",
                difficulty = McqDifficulty.MEDIUM,
                board = EducationBoard.DINAJPUR,
                boardYear = 2025,
                isHighYield = true,
                detailedNoteEn = "HARD trap: If the wire is *stretched* to 2× length, A halves too, so resistance becomes 4×!",
                detailedNoteBn = "কঠিন ফাঁদ: তারটিকে টেনে লম্বা করে দ্বিগুণ করলে প্রস্থচ্ছেদ অর্ধেক হয়ে যায়—তখন রোধ ৪ গুণ হয়!"
            ),
            StudyMcq(
                id = "phy_c3_b3",
                questionEn = "What is the SI unit of electrical power?",
                questionBn = "তড়িৎ ক্ষমতার SI একক কোনটি?",
                optionsEn = listOf("Joule", "Watt", "Volt", "Ampere"),
                optionsBn = listOf("জুল", "ওয়াট", "ভোল্ট", "অ্যাম্পিয়ার"),
                correctIndex = 1,
                explanationEn = "Power P = VI = W/t is measured in Watts (J/s).",
                explanationBn = "ক্ষমতা P = VI = W/t এর SI একক ওয়াট (W)।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.BARISHAL,
                boardYear = 2023,
                isHighYield = false,
                detailedNoteEn = "Remember the trio: P = VI = I²R = V²/R.",
                detailedNoteBn = "মনে রাখো: P = VI = I²R = V²/R।"
            )
        ),

        // ---------------- CHEMISTRY ----------------
        "chem_c1" to listOf(
            StudyMcq(
                id = "chem_c1_b1",
                questionEn = "Which subatomic particle determines the atomic number of an element?",
                questionBn = "কোন মৌলিক কণিকার সংখ্যা দ্বারা মৌলের পারমাণবিক সংখ্যা নির্ধারিত হয়?",
                optionsEn = listOf("Neutron", "Proton", "Positron", "Mass number"),
                optionsBn = listOf("নিউট্রন", "প্রোটন", "পজিট্রন", "ভরসংখ্যা"),
                correctIndex = 1,
                explanationEn = "Atomic number Z equals the number of protons in the nucleus.",
                explanationBn = "নিউক্লিয়াসে অবস্থিত প্রোটন সংখ্যাই হলো পারমাণবিক সংখ্যা (Z)।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.DHAKA,
                boardYear = 2025,
                isHighYield = true,
                detailedNoteEn = "Isotopes have the same proton number (Z) but different neutron numbers.",
                detailedNoteBn = "আইসোটোপের প্রোটন সংখ্যা (Z) সমান কিন্তু নিউট্রন ও ভরসংখ্যা ভিন্ন হয়।"
            ),
            StudyMcq(
                id = "chem_c1_b2",
                questionEn = "How does atomic radius change from left to right across a period?",
                questionBn = "পর্যায় সারণির একই পর্যায়ে বাম থেকে ডানে গেলে পারমাণবিক ব্যাসার্ধ কী হয়?",
                optionsEn = listOf("Increases", "Decreases", "Stays same", "First increases"),
                optionsBn = listOf("বৃদ্ধি পায়", "হ্রাস পায়", "অপরিবর্তিত থাকে", "প্রথমে বাড়ে"),
                correctIndex = 1,
                explanationEn = "Higher nuclear charge pulls electrons closer in the same shell, shrinking radius.",
                explanationBn = "শক্তিস্তর একই থাকে কিন্তু নিউক্লিয়াসে ধনাত্মক চার্জ বাড়ায় ইলেকট্রনগুলো কাছে টেনে আনে।",
                difficulty = McqDifficulty.MEDIUM,
                board = EducationBoard.RAJSHAHI,
                boardYear = 2025,
                isHighYield = true,
                detailedNoteEn = "Down a group → radius increases; across a period → ionization energy & electronegativity increase.",
                detailedNoteBn = "গ্রুপে উপর থেকে নিচে ব্যাসার্ধ বাড়ে; পর্যায়ে বাম থেকে ডানে আয়নীকরণ শক্তি ও তড়িৎ ঋণাত্মকতা বাড়ে।"
            )
        ),
        "chem_c2" to listOf(
            StudyMcq(
                id = "chem_c2_b1",
                questionEn = "How many molecules are present in 1 mole of CO₂ gas?",
                questionBn = "১ মোল CO₂ গ্যাসে কতটি অণু থাকে?",
                optionsEn = listOf("6.023 × 10²²", "6.023 × 10²³", "22.4 × 10²³", "44 × 10²³"),
                optionsBn = listOf("6.023 × 10²²", "6.023 × 10²³", "22.4 × 10²³", "44 × 10²³"),
                correctIndex = 1,
                explanationEn = "1 mole of any substance contains Avogadro's number: 6.023 × 10²³ particles.",
                explanationBn = "যে কোনো পদার্থের ১ মোলে অ্যাভোগাড্রো সংখ্যক (6.023 × 10²³) অণু থাকে।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.CUMILLA,
                boardYear = 2025,
                isHighYield = true,
                detailedNoteEn = "At STP, 1 mole of any ideal gas occupies 22.4 Liters.",
                detailedNoteBn = "প্রমাণ তাপমাত্রা ও চাপে (STP) যে কোনো ১ মোল গ্যাসের আয়তন ২২.৪ লিটার।"
            ),
            StudyMcq(
                id = "chem_c2_b2",
                questionEn = "What is the volume of 22 g of CO₂ at STP? (Molar mass of CO₂ = 44 g/mol)",
                questionBn = "প্রমাণ অবস্থায় (STP) ২২ গ্রাম CO₂ গ্যাসের আয়তন কত?",
                optionsEn = listOf("5.6 L", "11.2 L", "22.4 L", "44.8 L"),
                optionsBn = listOf("৫.৬ লি.", "১১.২ লি.", "২২.৪ লি.", "৪৪.৮ লি."),
                correctIndex = 1,
                explanationEn = "n = 22/44 = 0.5 mol → V = 0.5 × 22.4 = 11.2 L.",
                explanationBn = "মোল সংখ্যা n = 22/44 = 0.5 mol; তাই আয়তন = 0.5 × 22.4 = ১১.২ লিটার।",
                difficulty = McqDifficulty.MEDIUM,
                board = EducationBoard.MYMENSINGH,
                boardYear = 2024,
                isHighYield = true,
                detailedNoteEn = "Formula triangle: n = w/M = V/22.4 = N/6.023×10²³ = S×V(L).",
                detailedNoteBn = "মাস্টার সূত্র: n = w/M = V/22.4 = N/(6.023×10²³) = S×V(লি.)।"
            )
        ),

        // ---------------- BIOLOGY ----------------
        "bio_c1" to listOf(
            StudyMcq(
                id = "bio_c1_b1",
                questionEn = "How many ATP molecules are produced from complete aerobic respiration of 1 glucose molecule?",
                questionBn = "১ অণু গ্লুকোজের সম্পূর্ণ সবাত শ্বসনে মোট কতটি ATP উৎপন্ন হয়?",
                optionsEn = listOf("2 ATP", "18 ATP", "36 ATP", "38 ATP"),
                optionsBn = listOf("২টি ATP", "১৮টি ATP", "৩৬টি ATP", "৩৮টি ATP"),
                correctIndex = 3,
                explanationEn = "Standard NCTB SSC textbook cites net 38 ATP from 1 glucose in aerobic respiration.",
                explanationBn = "NCTB নবম-দশম জীববিজ্ঞান বই অনুযায়ী সবাত শ্বসনে ১ অণু গ্লুকোজ থেকে ৩৮টি ATP উৎপন্ন হয়।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.DHAKA,
                boardYear = 2025,
                isHighYield = true,
                detailedNoteEn = "Anaerobic respiration yields only 2 ATP; Krebs cycle runs in the mitochondria.",
                detailedNoteBn = "অবাত শ্বসনে মাত্র ২টি ATP তৈরি হয়; ক্রেবস চক্র ঘটে মাইটোকন্ড্রিয়ায়।"
            ),
            StudyMcq(
                id = "bio_c1_b2",
                questionEn = "Which organelle is called the 'powerhouse of the cell'?",
                questionBn = "কোষের কোন অঙ্গাণুকে 'পাওয়ারহাউস' বা শক্তিঘর বলা হয়?",
                optionsEn = listOf("Ribosome", "Mitochondrion", "Golgi body", "Lysosome"),
                optionsBn = listOf("রাইবোসোম", "মাইটোকন্ড্রিয়া", "গলজি বস্তু", "লাইসোসোম"),
                correctIndex = 1,
                explanationEn = "Mitochondria carry out cellular respiration and generate ATP energy.",
                explanationBn = "মাইটোকন্ড্রিয়ায় কোষীয় শ্বসন ঘটে এবং শক্তি (ATP) উৎপন্ন হয়।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.SYLHET,
                boardYear = 2024,
                isHighYield = true,
                detailedNoteEn = "Ribosome = protein factory; Chloroplast = food kitchen (in plants).",
                detailedNoteBn = "রাইবোসোম = প্রোটিন তৈরির কারখানা; ক্লোরোপ্লাস্ট = খাদ্য তৈরির রান্নাঘর।"
            )
        ),
        "bio_c2" to listOf(
            StudyMcq(
                id = "bio_c2_b1",
                questionEn = "What is the functional and structural unit of the human kidney?",
                questionBn = "মানবদেহের বৃক্কের (কিডনির) গঠন ও কাজের একক কোনটি?",
                optionsEn = listOf("Neuron", "Nephron", "Alveolus", "Villus"),
                optionsBn = listOf("নিউরন", "নেফ্রন", "অ্যালভিওলাস", "ভিলাই"),
                correctIndex = 1,
                explanationEn = "Each kidney contains about 1 million nephrons that filter blood to form urine.",
                explanationBn = "প্রতিটি বৃক্কে প্রায় ১০ লক্ষ নেফ্রন থাকে যা রক্ত ছাঁকনের মাধ্যমে মূত্র তৈরি করে।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.CHATTOGRAM,
                boardYear = 2024,
                isHighYield = true,
                detailedNoteEn = "Neuron = nervous system unit; Nephron = kidney unit; Alveolus = lung unit.",
                detailedNoteBn = "নিউরন = স্নায়ুতন্ত্রের একক; নেফ্রন = বৃক্কের একক; অ্যালভিওলাস = ফুসফুসের একক।"
            )
        ),

        // ---------------- GENERAL MATH ----------------
        "math_c1" to listOf(
            StudyMcq(
                id = "math_c1_b1",
                questionEn = "If a + 1/a = 3, what is the value of a² + 1/a²?",
                questionBn = "a + 1/a = 3 হলে, a² + 1/a² এর মান কত?",
                optionsEn = listOf("5", "7", "9", "11"),
                optionsBn = listOf("৫", "৭", "৯", "১১"),
                correctIndex = 1,
                explanationEn = "a² + 1/a² = (a + 1/a)² − 2 = 3² − 2 = 7.",
                explanationBn = "a² + 1/a² = (a + 1/a)² − 2 = 9 − 2 = ৭।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.DHAKA,
                boardYear = 2025,
                isHighYield = true,
                detailedNoteEn = "Board shortcut: If x + 1/x = k, then x² + 1/x² = k² − 2 and x³ + 1/x³ = k³ − 3k.",
                detailedNoteBn = "সুপার শর্টকাট: x + 1/x = k হলে x² + 1/x² = k² − 2 এবং x³ + 1/x³ = k³ − 3k।"
            )
        ),
        "math_c2" to listOf(
            StudyMcq(
                id = "math_c2_b1",
                questionEn = "What is the value of log₂(32)?",
                questionBn = "log₂(32) এর মান কত?",
                optionsEn = listOf("3", "4", "5", "6"),
                optionsBn = listOf("৩", "৪", "৫", "৬"),
                correctIndex = 2,
                explanationEn = "32 = 2⁵, so log₂(2⁵) = 5.",
                explanationBn = "32 = 2⁵ হওয়ায় log₂(2⁵) = ৫।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.JASHORE,
                boardYear = 2025,
                isHighYield = true,
                detailedNoteEn = "Remember: log_a(1) = 0 and log_a(a) = 1 for any valid base a > 0, a ≠ 1.",
                detailedNoteBn = "মনে রাখো: যে কোনো বৈধ ভিত্তির জন্য log_a(1) = 0 এবং log_a(a) = 1।"
            )
        ),
        "math_c3" to listOf(
            StudyMcq(
                id = "math_c3_b1",
                questionEn = "If sin θ = ½ and θ is acute, what is the value of tan θ?",
                questionBn = "sin θ = ½ (θ সূক্ষ্মকোণ) হলে tan θ এর মান কত?",
                optionsEn = listOf("1/√3", "1", "√3", "√3/2"),
                optionsBn = listOf("1/√3", "1", "√3", "√3/2"),
                correctIndex = 0,
                explanationEn = "θ = 30°, and tan 30° = 1/√3.",
                explanationBn = "sin 30° = ½ হওয়ায় θ = 30°, আর tan 30° = 1/√3।",
                difficulty = McqDifficulty.MEDIUM,
                board = EducationBoard.RAJSHAHI,
                boardYear = 2025,
                isHighYield = true,
                detailedNoteEn = "Guaranteed board table: Memorize sin/cos/tan for 0°, 30°, 45°, 60°, 90° cold.",
                detailedNoteBn = "নিশ্চিত বোর্ড প্রশ্ন: 0°, 30°, 45°, 60°, 90° এর sin, cos, tan মান মুখস্থ রাখবে।"
            )
        ),
        "math_c4" to listOf(
            StudyMcq(
                id = "math_c4_b1",
                questionEn = "Which cumulative frequency graph is used to find the Median from grouped data?",
                questionBn = "শ্রেণিবিন্যস্ত উপাত্ত থেকে মধ্যক নির্ণয়ে কোন লেখচিত্র ব্যবহৃত হয়?",
                optionsEn = listOf("Bar chart", "Pie chart", "Ogive curve", "Histogram only"),
                optionsBn = listOf("স্তম্ভলেখ", "পাইচিত্র", "অজিভ রেখা", "শুধু আয়তলেখ"),
                correctIndex = 2,
                explanationEn = "An Ogive (cumulative frequency curve) allows reading the median directly at n/2.",
                explanationBn = "অজিভ রেখা (ক্রমযোজিত গণসংখ্যা লেখচিত্র) থেকে n/2 বরাবর মধ্যক নির্ণয় করা যায়।",
                difficulty = McqDifficulty.MEDIUM,
                board = EducationBoard.DINAJPUR,
                boardYear = 2024,
                isHighYield = true,
                detailedNoteEn = "Histogram → Mode; Ogive curve → Median; Frequency Polygon → overall distribution trend.",
                detailedNoteBn = "আয়তলেখ → প্রচুরক; অজিভ রেখা → মধ্যক; গণসংখ্যা বহুভুজ → উপাত্তের বণ্টন।"
            )
        ),

        // ---------------- HIGHER MATH ----------------
        "hmath_c1" to listOf(
            StudyMcq(
                id = "hmath_c1_b1",
                questionEn = "What is the discriminant of the quadratic equation ax² + bx + c = 0?",
                questionBn = "ax² + bx + c = 0 দ্বিঘাত সমীকরণের নিশ্চায়ক (discriminant) কোনটি?",
                optionsEn = listOf("b² + 4ac", "b² − 4ac", "4ac − b²", "√(b² − 4ac)"),
                optionsBn = listOf("b² + 4ac", "b² − 4ac", "4ac − b²", "√(b² − 4ac)"),
                correctIndex = 1,
                explanationEn = "D = b² − 4ac determines whether roots are real, equal, or complex.",
                explanationBn = "D = b² − 4ac দ্বারা মূলের প্রকৃতি (বাস্তব, সমান না কাল্পনিক) নির্ণয় করা হয়।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.CUMILLA,
                boardYear = 2025,
                isHighYield = true,
                detailedNoteEn = "D > 0: two distinct real roots; D = 0: equal real roots; D < 0: no real roots.",
                detailedNoteBn = "D > 0 হলে মূলদ্বয় বাস্তব ও অসমান; D = 0 হলে সমান; D < 0 হলে বাস্তব মূল নেই।"
            )
        ),
        "hmath_c2" to listOf(
            StudyMcq(
                id = "hmath_c2_b1",
                questionEn = "In coordinate geometry, what is the slope of the line y = 3x − 7?",
                questionBn = "স্থানাঙ্ক জ্যামিতিতে y = 3x − 7 সরলরেখার ঢাল কত?",
                optionsEn = listOf("−7", "3", "7", "1/3"),
                optionsBn = listOf("−৭", "৩", "৭", "1/3"),
                correctIndex = 1,
                explanationEn = "Comparing with y = mx + c, slope m = 3 and y-intercept c = −7.",
                explanationBn = "y = mx + c এর সাথে তুলনা করলে ঢাল m = ৩ এবং y-অক্ষের ছেদক c = −৭।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.BARISHAL,
                boardYear = 2024,
                isHighYield = true,
                detailedNoteEn = "Parallel lines share equal slopes (m₁ = m₂); perpendicular lines satisfy m₁·m₂ = −1.",
                detailedNoteBn = "সমান্তরাল রেখার ঢাল সমান (m₁ = m₂); লম্ব রেখার ক্ষেত্রে m₁·m₂ = −1।"
            )
        ),

        // ---------------- ICT ----------------
        "ict_c1" to listOf(
            StudyMcq(
                id = "ict_c1_b1",
                questionEn = "Which of the following is an example of e-Governance in Bangladesh?",
                questionBn = "নিচের কোনটি বাংলাদেশে ই-গভর্ন্যান্সের উদাহরণ?",
                optionsEn = listOf("Offline ledger", "Online exam result portal", "Handwritten letter", "Chalkboard notice"),
                optionsBn = listOf("অফলাইন খাতা", "অনলাইনে পরীক্ষার ফলাফল প্রকাশ", "হাতে লেখা চিঠি", "বোর্ডে নোটিশ"),
                correctIndex = 1,
                explanationEn = "Publishing SSC results online & via SMS delivers government service digitally.",
                explanationBn = "ওয়েবসাইট ও এসএমএসে ফলাফল প্রকাশ সরকারি সেবাকে ডিজিটালভাবে পৌঁছে দেওয়ার উদাহরণ।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.MYMENSINGH,
                boardYear = 2025,
                isHighYield = true,
                detailedNoteEn = "SSC 2027 Tip: Double-check ICT marks circular on nctb.gov.bd as ICT carries 50 marks total (25 Theory + 25 Practical).",
                detailedNoteBn = "SSC 2027 টিপস: আইসিটির মোট নম্বর ৫০ (তত্ত্বীয় ২৫ + ব্যবহারিক ২৫) — চূড়ান্ত মানবণ্টন এনসিটিবি নোটিশে মিলিয়ে নিবে।"
            )
        ),
        "ict_c2" to listOf(
            StudyMcq(
                id = "ict_c2_b1",
                questionEn = "Which HTML tag creates a single table row?",
                questionBn = "HTML-এ টেবিলের একটি সারি (row) তৈরি করতে কোন ট্যাগ ব্যবহৃত হয়?",
                optionsEn = listOf("<table>", "<tr>", "<td>", "<th>"),
                optionsBn = listOf("<table>", "<tr>", "<td>", "<th>"),
                correctIndex = 1,
                explanationEn = "<tr> defines a row, <td> defines data cells, and <th> defines header cells.",
                explanationBn = "<tr> সারি, <td> ডেটা সেল এবং <th> হেডার সেল তৈরি করে।",
                difficulty = McqDifficulty.MEDIUM,
                board = EducationBoard.DHAKA,
                boardYear = 2025,
                isHighYield = true,
                detailedNoteEn = "Board favorite: Remember rowspan merges vertically, colspan merges horizontally.",
                detailedNoteBn = "বোর্ডের প্রিয় প্রশ্ন: rowspan উল্লম্বভাবে (নিচে) এবং colspan অনুভূমিকভাবে (পাশে) ঘর যুক্ত করে।"
            )
        ),

        // ---------------- BANGLA 1 & 2 ----------------
        "bn1_c1" to listOf(
            StudyMcq(
                id = "bn1_c1_b1",
                questionEn = "Who wrote the short story 'Aparichita'?",
                questionBn = "'অপরিচিতা' ছোটগল্পটির রচয়িতা কে?",
                optionsEn = listOf("Kazi Nazrul Islam", "Rabindranath Tagore", "Sarat Chandra", "Manik Bandopadhyay"),
                optionsBn = listOf("কাজী নজরুল ইসলাম", "রবীন্দ্রনাথ ঠাকুর", "শরৎচন্দ্র চট্টোপাধ্যায়", "মানিক বন্দ্যোপাধ্যায়"),
                correctIndex = 1,
                explanationEn = "'Aparichita' is one of Rabindranath Tagore's most frequently tested SSC prose pieces.",
                explanationBn = "'অপরিচিতা' রবীন্দ্রনাথ ঠাকুর রচিত যৌতুকবিরোধী একটি কালজয়ী ছোটগল্প।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.DHAKA,
                boardYear = 2025,
                isHighYield = true,
                detailedNoteEn = "Key characters: Anupam, Kalyani, Shambhunath Sen — frequent CQ stems.",
                detailedNoteBn = "গুরুত্বপূর্ণ চরিত্র: অনুপম, কল্যাণী, শম্ভুনাথ সেন — বোর্ড সৃজনশীলে প্রায়ই আসে।"
            )
        ),
        "bn1_c2" to listOf(
            StudyMcq(
                id = "bn1_c2_b1",
                questionEn = "Michael Madhusudan Dutt wrote 'Kopotaksho Nod' in which poetic form?",
                questionBn = "মাইকেল মধুসূদন দত্তের 'কপোতাক্ষ নদ' কবিতাটি কোন ধরনের কবিতা?",
                optionsEn = listOf("Ballad", "Sonnet (14 lines)", "Epic", "Elegy"),
                optionsBn = listOf("গীতিকা", "চতুর্দশপদী কবিতা (সনেট)", "মহাকাব্য", "শোককবিতা"),
                correctIndex = 1,
                explanationEn = "It is a 14-line Petrarchan sonnet written in Versailles with longing for home.",
                explanationBn = "এটি ১৪ চরণের একটি চতুর্দশপদী কবিতা বা সনেট (অষ্টক + ষটক)।",
                difficulty = McqDifficulty.MEDIUM,
                board = EducationBoard.JASHORE,
                boardYear = 2024,
                isHighYield = true,
                detailedNoteEn = "First 8 lines = Octave (ভাবের প্রবর্তনা); Last 6 lines = Sestet (ভাবের পরিণতি).",
                detailedNoteBn = "প্রথম ৮ চরণ = অষ্টক (ভাবের প্রবর্তনা); শেষ ৬ চরণ = ষটক (ভাবের পরিণতি)।"
            )
        ),
        "bn2_c2" to listOf(
            StudyMcq(
                id = "bn2_c2_b1",
                questionEn = "In SSC 2027 Bangla 2nd Paper, which writing task carries 10 marks replacing translation?",
                questionBn = "SSC 2027 বাংলা ২য় পত্রে অনুবাদের পরিবর্তে কোনটি ১০ নম্বরের জন্য অন্তর্ভুক্ত হয়েছে?",
                optionsEn = listOf("Translation", "News Report Writing", "Dictation", "Quiz"),
                optionsBn = listOf("অনুবাদ", "প্রতিবেদন প্রণয়ন", "শ্রুতিলিপি", "কুইজ"),
                correctIndex = 1,
                explanationEn = "SSC 2027 Bangla 2nd Paper keeps 70 writing + 30 grammar MCQs, including 10 marks for report writing.",
                explanationBn = "নতুন কাঠামোতে বাংলা ২য় পত্রে ৭০ রচনামূলক + ৩০ MCQ, যার মধ্যে প্রতিবেদন প্রণয়নে ১০ নম্বর রয়েছে।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.ALL,
                boardYear = 2027,
                isHighYield = true,
                detailedNoteEn = "Practice headlines, date/place dateline, and formal objective tone for full report marks.",
                detailedNoteBn = "প্রতিবেদনে শিরোনাম, তারিখ-স্থান ও বস্তুনিষ্ঠ ভাষা ব্যবহার করলে ভালো নম্বর পাওয়া যায়।"
            )
        ),

        // ---------------- ENGLISH 1 & 2 ----------------
        "en2_c1" to listOf(
            StudyMcq(
                id = "en2_c1_b1",
                questionEn = "Choose the correct right form of verb: 'Neither he nor his friends ___ present.'",
                questionBn = "সঠিক verb ফর্ম বেছে নাও: 'Neither he nor his friends ___ present.'",
                optionsEn = listOf("is", "was", "were", "has been"),
                optionsBn = listOf("is", "was", "were", "has been"),
                correctIndex = 2,
                explanationEn = "With 'neither...nor', the verb agrees with the nearest subject ('friends' = plural).",
                explanationBn = "'neither...nor' থাকলে verb নিকটতম subject ('friends' বহুবচন) অনুযায়ী হয়।",
                difficulty = McqDifficulty.HARD,
                board = EducationBoard.RAJSHAHI,
                boardYear = 2025,
                isHighYield = true,
                detailedNoteEn = "High-frequency board grammar trap in Right Forms of Verbs across all 9 boards!",
                detailedNoteBn = "সকল বোর্ডের Right Forms of Verbs প্রশ্নে এই নিয়মটি প্রায়ই আসে।"
            )
        ),
        "en2_c2" to listOf(
            StudyMcq(
                id = "en2_c2_b1",
                questionEn = "Pick the correct passive voice: 'Open the door.'",
                questionBn = "সঠিক passive voice কোনটি: 'Open the door.'",
                optionsEn = listOf("The door is opened.", "Let the door be opened.", "Let the door opened.", "The door let be open."),
                optionsBn = listOf("The door is opened.", "Let the door be opened.", "Let the door opened.", "The door let be open."),
                correctIndex = 1,
                explanationEn = "Imperative commands take: Let + object + be + V3.",
                explanationBn = "আদেশসূচক বাক্যের passive গঠন: Let + object + be + V3।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.CHATTOGRAM,
                boardYear = 2024,
                isHighYield = true,
                detailedNoteEn = "Don't forget 'be' before past participle in imperative passive transformations.",
                detailedNoteBn = "Imperative passive-এ V3 এর আগে 'be' বসাতে ভুলবে না।"
            )
        ),

        // ---------------- BUSINESS STUDIES ----------------
        "acc_c1" to listOf(
            StudyMcq(
                id = "acc_c1_b1",
                questionEn = "If Owner's Equity is ৳80,000 and Liabilities are ৳45,000, what are Total Assets?",
                questionBn = "মালিকানাস্বত্ব ৮০,০০০ টাকা এবং দায় ৪৫,০০০ টাকা হলে মোট সম্পদ কত?",
                optionsEn = listOf("৳35,000", "৳80,000", "৳125,000", "৳160,000"),
                optionsBn = listOf("৩৫,০০০ টাকা", "৮০,০০০ টাকা", "১,২৫,০০০ টাকা", "১,৬০,০০০ টাকা"),
                correctIndex = 2,
                explanationEn = "A = L + E = 45,000 + 80,000 = ৳125,000.",
                explanationBn = "হিসাব সমীকরণ: A = L + E = ৪৫,০০০ + ৮০,০০০ = ১,২৫,০০০ টাকা।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.DHAKA,
                boardYear = 2025,
                isHighYield = true,
                detailedNoteEn = "Always verify every transaction preserves A = L + E.",
                detailedNoteBn = "প্রতিটি লেনদেনেই A = L + E সমীকরণের সমতা বজায় থাকে।"
            )
        ),
        "fin_c1" to listOf(
            StudyMcq(
                id = "fin_c1_b1",
                questionEn = "Which method calculates how many years it takes to recover an initial investment?",
                questionBn = "প্রাথমিক বিনিয়োগ কত বছরে ফেরত আসবে তা কোন পদ্ধতিতে নির্ণয় করা হয়?",
                optionsEn = listOf("ARR", "Payback Period", "EAR", "Compound Interest"),
                optionsBn = listOf("গড় মুনাফার হার (ARR)", "পে-ব্যাক সময়", "কার্যকরী সুদের হার", "চক্রবৃদ্ধি সুদ"),
                correctIndex = 1,
                explanationEn = "Payback Period measures investment recovery duration; lower PBP is preferred.",
                explanationBn = "পে-ব্যাক সময় (PBP) বিনিয়োগ পুনরুদ্ধারের সময় নির্ণয় করে; কম PBP উত্তম।",
                difficulty = McqDifficulty.MEDIUM,
                board = EducationBoard.CUMILLA,
                boardYear = 2025,
                isHighYield = true,
                detailedNoteEn = "SSC 2027 update: Finance & Banking includes 15 short-answer questions (answer 10).",
                detailedNoteBn = "SSC 2027 আপডেট: ফিন্যান্স ও ব্যাংকিংয়ে ১৫টি সংক্ষিপ্ত প্রশ্ন থেকে ১০টির উত্তর দিতে হবে।"
            )
        ),
        "bus_c1" to listOf(
            StudyMcq(
                id = "bus_c1_b1",
                questionEn = "Which form of business has unlimited liability and easiest formation?",
                questionBn = "কোন ব্যবসায় সংগঠনের গঠন সবচেয়ে সহজ কিন্তু মালিকের দায় অসীম?",
                optionsEn = listOf("Public Ltd. Co.", "Sole Proprietorship", "Cooperative", "State Enterprise"),
                optionsBn = listOf("পাবলিক লি. কোম্পানি", "একমালিকানা ব্যবসায়", "সমবায় সমিতি", "রাষ্ট্রীয় ব্যবসায়"),
                correctIndex = 1,
                explanationEn = "Sole proprietorship is easy to start, yet the owner bears unlimited liability.",
                explanationBn = "একমালিকানা ব্যবসায় সহজে শুরু করা যায়, তবে মালিকের দায় অসীম।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.SYLHET,
                boardYear = 2024,
                isHighYield = true,
                detailedNoteEn = "Compare Partnership (2–20 general, 2–10 banking) vs. Company (separate legal entity).",
                detailedNoteBn = "অংশীদারি ব্যবসায় সদস্য ২–২০ (ব্যাংকিংয়ে ২–১০); কোম্পানির রয়েছে কৃত্রিম ব্যক্তিসত্ত্বা।"
            )
        ),

        // ---------------- HUMANITIES ----------------
        "hist_c1" to listOf(
            StudyMcq(
                id = "hist_c1_b1",
                questionEn = "When was the Historic 6-Point Demand formally announced?",
                questionBn = "ঐতিহাসিক ৬-দফা দাবি আনুষ্ঠানিকভাবে কবে ঘোষণা করা হয়?",
                optionsEn = listOf("1952", "1954", "1966", "1969"),
                optionsBn = listOf("১৯৫২", "১৯৫৪", "১৯৬৬", "১৯৬৯"),
                correctIndex = 2,
                explanationEn = "The 6-Point Charter for autonomy was announced in Lahore in February 1966.",
                explanationBn = "১৯৬৬ সালের ফেব্রুয়ারিতে লাহোরে ঐতিহাসিক ৬-দফা দাবি উত্থাপিত হয়।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.DHAKA,
                boardYear = 2024,
                isHighYield = true,
                detailedNoteEn = "Chronology to memorize: 1952 → 1954 → 1966 → 1969 → 1970 → 1971.",
                detailedNoteBn = "অবশ্যই মনে রাখো: ১৯৫২ → ১৯৫৪ → ১৯৬৬ → ১৯৬৯ → ১৯৭০ → ১৯৭১।"
            )
        ),
        "econ_c1" to listOf(
            StudyMcq(
                id = "econ_c1_b1",
                questionEn = "According to the Law of Demand, when price rises (ceteris paribus), quantity demanded:",
                questionBn = "চাহিদা বিধি অনুসারে অন্যান্য অবস্থা অপরিবর্তিত থাকলে দাম বাড়লে চাহিদার পরিমাণ কী হয়?",
                optionsEn = listOf("Rises", "Falls", "Stays constant", "Doubles"),
                optionsBn = listOf("বাড়ে", "কমে", "স্থির থাকে", "দ্বিগুণ হয়"),
                correctIndex = 1,
                explanationEn = "Price and quantity demanded have an inverse relationship, giving a downward-sloping curve.",
                explanationBn = "দাম ও চাহিদার বিপরীত সম্পর্ক থাকায় চাহিদা রেখা বাম থেকে ডানে নিম্নগামী হয়।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.RAJSHAHI,
                boardYear = 2025,
                isHighYield = true,
                detailedNoteEn = "Supply curve slopes upward (positive relationship); intersection = market equilibrium.",
                detailedNoteBn = "জোগান রেখা ঊর্ধ্বগামী (ধনাত্মক সম্পর্ক); চাহিদা ও জোগানের ছেদবিন্দু = ভারসাম্য।"
            )
        ),
        "civ_c1" to listOf(
            StudyMcq(
                id = "civ_c1_b1",
                questionEn = "Which organ of the state is responsible for making laws?",
                questionBn = "রাষ্ট্রের কোন বিভাগ আইন প্রণয়নের দায়িত্ব পালন করে?",
                optionsEn = listOf("Executive", "Legislature", "Judiciary", "Police"),
                optionsBn = listOf("শাসন বিভাগ", "আইন বিভাগ", "বিচার বিভাগ", "পুলিশ"),
                correctIndex = 1,
                explanationEn = "The Legislature (Jatiya Sangsad in Bangladesh) enacts and amends laws.",
                explanationBn = "আইন বিভাগ (বাংলাদেশে জাতীয় সংসদ) আইন প্রণয়ন ও সংশোধন করে।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.DINAJPUR,
                boardYear = 2024,
                isHighYield = true,
                detailedNoteEn = "Three organs: Legislature makes laws, Executive enforces laws, Judiciary interprets laws.",
                detailedNoteBn = "তিন অঙ্গ: আইন বিভাগ তৈরি করে, শাসন বিভাগ প্রয়োগ করে, বিচার বিভাগ রক্ষা করে।"
            )
        ),
        "geo_c1" to listOf(
            StudyMcq(
                id = "geo_c1_b1",
                questionEn = "Which imaginary line divides the Earth into Northern and Southern Hemispheres?",
                questionBn = "কোন কাল্পনিক রেখা পৃথিবীকে উত্তর ও দক্ষিণ গোলার্ধে বিভক্ত করে?",
                optionsEn = listOf("Prime Meridian", "Equator (0°)", "Tropic of Cancer", "Arctic Circle"),
                optionsBn = listOf("মূলমধ্যরেখা", "নিরক্ষরেখা (০°)", "কর্কটক্রান্তি রেখা", "সুমেরুবৃত্ত"),
                correctIndex = 1,
                explanationEn = "The Equator lies at 0° latitude and splits Earth into Northern and Southern Hemispheres.",
                explanationBn = "০° অক্ষরেখা বা নিরক্ষরেখা পৃথিবীকে উত্তর ও দক্ষিণ গোলার্ধে ভাগ করে।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.BARISHAL,
                boardYear = 2025,
                isHighYield = true,
                detailedNoteEn = "1° longitude difference = 4 minutes time difference (important for math problems!).",
                detailedNoteBn = "১° দ্রাঘিমার পার্থক্যে সময়ের পার্থক্য ৪ মিনিট (সময়ের অঙ্কের জন্য অত্যন্ত জরুরি)।"
            )
        ),
        "bgs_c1" to listOf(
            StudyMcq(
                id = "bgs_c1_b1",
                questionEn = "In which year was the historic Language Movement of East Bengal?",
                questionBn = "ঐতিহাসিক ভাষা আন্দোলন কত সালে সংঘটিত হয়?",
                optionsEn = listOf("1948", "1952", "1956", "1971"),
                optionsBn = listOf("১৯৪৮", "১৯৫২", "১৯৫৬", "১৯৭১"),
                correctIndex = 1,
                explanationEn = "On 21 February 1952, students sacrificed their lives for Bangla as a state language.",
                explanationBn = "১৯৫২ সালের ২১শে ফেব্রুয়ারি বাংলাকে রাষ্ট্রভাষা করার দাবিতে ভাষা শহিদরা প্রাণ দেন।",
                difficulty = McqDifficulty.EASY,
                board = EducationBoard.ALL,
                boardYear = 2025,
                isHighYield = true,
                detailedNoteEn = "21 February is observed worldwide as International Mother Language Day (UNESCO, 1999).",
                detailedNoteBn = "ইউনেস্কো ১৯৯৯ সালে ২১শে ফেব্রুয়ারিকে আন্তর্জাতিক মাতৃভাষা দিবস ঘোষণা করে।"
            )
        )
    )

    val boardCqsByChapterId: Map<String, List<CreativeQuestion>> = mapOf(
        "phy_c2" to listOf(
            CreativeQuestion(
                id = "cq_phy_c2_b1",
                stemEn = "A 1,000 kg car accelerates from 10 m/s to 20 m/s in 5 seconds on a straight road.",
                stemBn = "১০০০ কেজি ভরের একটি গাড়ি সরলপথে ৫ সেকেন্ডে ১০ m/s থেকে ২০ m/s বেগে পৌঁছায়।",
                qAEn = "Define momentum. (1)",
                qABn = "ভরবেগ কাকে বলে? (১)",
                qBEn = "Why does a passenger lean forward when a bus brakes suddenly? (2)",
                qBBn = "চলন্ত বাস হঠাৎ ব্রেক করলে যাত্রীরা সামনের দিকে ঝুঁকে পড়ে কেন? (২)",
                qCEn = "Calculate the net force acting on the car. (3)",
                qCBn = "গাড়িটির ওপর প্রযুক্ত মোট বল নির্ণয় করো। (৩)",
                qDEn = "Analyze whether the car's kinetic energy doubled or increased more. (4)",
                qDBn = "গাড়িটির গতিশক্তি দ্বিগুণ হয়েছে না তার চেয়ে বেশি বেড়েছে—গাণিতিকভাবে বিশ্লেষণ করো। (৪)",
                hintEn = "a = (20−10)/5 = 2 m/s² → F = ma = 2000 N. Ek₁ = 50,000 J, Ek₂ = 200,000 J (4× increase!).",
                hintBn = "a = (20−10)/5 = 2 m/s² → F = ma = ২০০০ N। Ek₁ = ৫০,০০০ J, Ek₂ = ২,০০,০০০ J (৪ গুণ বৃদ্ধি!)।",
                board = EducationBoard.DHAKA,
                boardYear = 2025,
                isHighYield = true
            )
        ),
        "chem_c2" to listOf(
            CreativeQuestion(
                id = "cq_chem_c2_b1",
                stemEn = "A student dissolves 4 g of NaOH (molar mass = 40 g/mol) in water to prepare a 250 mL solution.",
                stemBn = "একজন শিক্ষার্থী ৪ গ্রাম NaOH (মোলার ভর ৪০) পানিতে দ্রবীভূত করে ২৫০ মি.লি. দ্রবণ তৈরি করল।",
                qAEn = "What is molarity? (1)",
                qABn = "মোলারিটি কাকে বলে? (১)",
                qBEn = "Why does 1 mole of H₂O and 1 mole of CO₂ have different masses? (2)",
                qBBn = "১ মোল H₂O ও ১ মোল CO₂-এর ভর ভিন্ন কেন? (২)",
                qCEn = "Calculate the molarity (S) of the prepared NaOH solution. (3)",
                qCBn = "প্রস্তুতকৃত NaOH দ্রবণের মোলারিটি (S) নির্ণয় করো। (৩)",
                qDEn = "How much extra water must be added to turn it into a 0.1 M solution? (4)",
                qDBn = "দ্রবণটিকে ০.১ M করতে অতিরিক্ত কতটুকু পানি যোগ করতে হবে—বিশ্লেষণ করো। (৪)",
                hintEn = "S = (1000×w)/(M×V) = (1000×4)/(40×250) = 0.4 M. Using V₁S₁=V₂S₂: 250×0.4 = V₂×0.1 → V₂=1000 mL → add 750 mL water.",
                hintBn = "S = (1000×w)/(M×V) = 0.4 M। V₁S₁=V₂S₂ অনুযায়ী V₂=১০০০ মি.লি. → অতিরিক্ত ৭৫০ মি.লি. পানি যোগ করতে হবে।",
                board = EducationBoard.RAJSHAHI,
                boardYear = 2025,
                isHighYield = true
            )
        ),
        "fin_c1" to listOf(
            CreativeQuestion(
                id = "cq_fin_c1_b1",
                stemEn = "Rafi deposits ৳50,000 in a bank offering 10% annual compound interest for 3 years.",
                stemBn = "রাফি ১০% বার্ষিক চক্রবৃদ্ধি সুদে ৩ বছরের জন্য ব্যাংকে ৫০,০০০ টাকা জমা রাখলেন।",
                qAEn = "What is compounding? (1)",
                qABn = "চক্রবৃদ্ধিকরণ কাকে বলে? (১)",
                qBEn = "Why is ৳1,000 today more valuable than ৳1,000 next year? (2)",
                qBBn = "ভবিষ্যতের ১০০০ টাকার চেয়ে আজকের ১০০০ টাকা অধিক মূল্যবান কেন? (২)",
                qCEn = "Find the future value (FV) after 3 years. (3)",
                qCBn = "৩ বছর পর রাফির প্রাপ্ত ভবিষ্যৎ মূল্য (FV) নির্ণয় করো। (৩)",
                qDEn = "If compounded semi-annually at the same rate, should Rafi switch? (4)",
                qDBn = "অর্ধবার্ষিক চক্রবৃদ্ধিতে সুদ দিলে কোনটি বেশি লাভজনক হবে—মতামত দাও। (৪)",
                hintEn = "Annual: FV = 50000×(1.10)³ = ৳66,550. Semi-annual: FV = 50000×(1.05)⁶ ≈ ৳67,004.78 (switch!).",
                hintBn = "বার্ষিক: FV = ৬৬,৫৫০ টাকা। অর্ধবার্ষিক: FV = 50000×(1.05)⁶ ≈ ৬৭,০০৫ টাকা (অর্ধবার্ষিক বেশি লাভজনক)।",
                board = EducationBoard.CUMILLA,
                boardYear = 2024,
                isHighYield = true
            )
        ),
        "econ_c1" to listOf(
            CreativeQuestion(
                id = "cq_econ_c1_b1",
                stemEn = "When mango price is ৳100/kg, demand is 40 kg and supply is 60 kg. At ৳80/kg, both demand and supply equal 50 kg.",
                stemBn = "আমের দাম ১০০ টাকা/কেজি হলে চাহিদা ৪০ কেজি ও জোগান ৬০ কেজি। ৮০ টাকা/কেজি হলে চাহিদা ও জোগান উভয়ই ৫০ কেজি হয়।",
                qAEn = "Define market equilibrium. (1)",
                qABn = "বাজার ভারসাম্য কাকে বলে? (১)",
                qBEn = "Why does the supply curve slope upward? (2)",
                qBBn = "জোগান রেখা বাম থেকে ডানে ঊর্ধ্বগামী হয় কেন? (২)",
                qCEn = "Identify equilibrium price and quantity from the stem. (3)",
                qCBn = "উদ্দীপক থেকে ভারসাম্য দাম ও পরিমাণ নির্ণয় করো। (৩)",
                qDEn = "Evaluate what happens to the market when price stays fixed at ৳100/kg. (4)",
                qDBn = "দাম ১০০ টাকা স্থির থাকলে বাজারে কী ধরনের অবস্থা সৃষ্টি হবে—বিশ্লেষণ করো। (৪)",
                hintEn = "Equilibrium: ৳80/kg & 50 kg. At ৳100/kg there is a surplus of 20 kg (60 − 40), pushing price down.",
                hintBn = "ভারসাম্য: ৮০ টাকা ও ৫০ কেজি। ১০০ টাকায় ২০ কেজি উদ্বৃত্ত জোগান তৈরি হয়, ফলে দাম কমে আসার প্রবণতা থাকে।",
                board = EducationBoard.CHATTOGRAM,
                boardYear = 2025,
                isHighYield = true
            )
        )
    )
}
