package com.example.data.study

enum class NewsCategory {
    SYLLABUS,
    MARKS_FORMAT,
    SUBJECT_CHANGE,
    RESULT_INFO
}

enum class TopicFrequency {
    VERY_HIGH,
    HIGH,
    MEDIUM
}

data class SscNewsItem(
    val id: String,
    val category: NewsCategory,
    val badgeEn: String,
    val badgeBn: String,
    val titleEn: String,
    val titleBn: String,
    val summaryEn: String,
    val summaryBn: String,
    val actionTipEn: String,
    val actionTipBn: String
)

data class SscMarksPattern(
    val id: String,
    val titleEn: String,
    val titleBn: String,
    val subjectsEn: String,
    val subjectsBn: String,
    val totalMarks: Int,
    val cqMarks: Int,
    val shortMarks: Int,
    val mcqMarks: Int,
    val practicalMarks: Int,
    val noteEn: String,
    val noteBn: String
)

data class BoardTopicTrend(
    val id: String,
    val subjectId: String,
    val subjectTitleEn: String,
    val subjectTitleBn: String,
    val groups: Set<StudyGroup>,
    val frequency: TopicFrequency,
    val chapterTitleEn: String,
    val chapterTitleBn: String,
    val boards: List<EducationBoard>,
    val analysisEn: String,
    val analysisBn: String,
    val strategyEn: String,
    val strategyBn: String
)

data class EducationBoardDirectoryItem(
    val board: EducationBoard,
    val regionEn: String,
    val regionBn: String,
    val smsCode: String
)

/**
 * Curated SSC 2027 news digest, NCTB marks distribution guidelines, high-frequency
 * board question pattern analysis, and Bangladesh Education Board directory.
 */
object SscBoardAnalysisData {

    val newsItems: List<SscNewsItem> = listOf(
        SscNewsItem(
            id = "news_full_syllabus",
            category = NewsCategory.SYLLABUS,
            badgeEn = "Confirmed",
            badgeBn = "নিশ্চিত",
            titleEn = "Full Syllabus Restored for SSC 2027",
            titleBn = "এসএসসি ২০২৭: পূর্ণাঙ্গ সিলেবাসে পরীক্ষা",
            summaryEn = "Unlike the shortened pandemic-era syllabi, NCTB announced SSC 2027 exams will cover the complete Class 9–10 textbook syllabus under the restored 2012 group-based framework (Science, Business Studies, Humanities).",
            summaryBn = "সংক্ষিপ্ত সিলেবাসের পরিবর্তে পুনরুদ্ধারকৃত ২০১২ শিক্ষাক্রমের অধীনে নবম-দশম শ্রেণির সম্পূর্ণ পাঠ্যবইয়ের ওপর এসএসসি ২০২৭ পরীক্ষা অনুষ্ঠিত হবে।",
            actionTipEn = "Do not skip chapters blindly — start early with high-frequency core chapters, then cover the full book.",
            actionTipBn = "কোনো অধ্যায় সম্পূর্ণ বাদ দিও না — প্রথমে বেশি আসা অধ্যায়গুলো শেষ করে তারপর পুরো বই রিভিশন দাও।"
        ),
        SscNewsItem(
            id = "news_marks_pattern",
            category = NewsCategory.MARKS_FORMAT,
            badgeEn = "Format",
            badgeBn = "মানবণ্টন",
            titleEn = "Updated CQ + Short-Answer + MCQ Mix",
            titleBn = "নতুন কাঠামো: সৃজনশীল + সংক্ষিপ্ত + MCQ",
            summaryEn = "Standard 100-mark theory papers (e.g., General Math, Humanities/Business non-practical) follow CQ 50 (5 of 8) + Short-Answer 20 (10 of 15) + MCQ 30. Practical science subjects split into Theory 75 (CQ 40 + Short 10 + MCQ 25) + Practical 25.",
            summaryBn = "সাধারণ ১০০ নম্বরের তত্ত্বীয় বিষয়ে সৃজনশীল ৫০ (৮টির মধ্যে ৫টি) + সংক্ষিপ্ত প্রশ্ন ২০ (১৫টির মধ্যে ১০টি) + MCQ ৩০। ব্যবহারিকযুক্ত বিষয়ে তত্ত্বীয় ৭৫ (CQ ৪০ + সংক্ষিপ্ত ১০ + MCQ ২৫) + ব্যবহারিক ২৫।",
            actionTipEn = "Always verify final subject circulars on nctb.gov.bd and practice writing crisp 2-mark short answers.",
            actionTipBn = "চূড়ান্ত নোটিশ nctb.gov.bd থেকে মিলিয়ে নেবে এবং ২ নম্বরের সংক্ষিপ্ত প্রশ্নের নির্ভুল উত্তর লেখা অনুশীলন করো।"
        ),
        SscNewsItem(
            id = "news_bangla2",
            category = NewsCategory.SUBJECT_CHANGE,
            badgeEn = "Updated",
            badgeBn = "আপডেট",
            titleEn = "Bangla 2nd Paper: News Report Replaces Translation",
            titleBn = "বাংলা ২য় পত্র: অনুবাদের বদলে প্রতিবেদন",
            summaryEn = "Bangla 2nd Paper allocates 70 marks for composition/writing (paragraph, letter/application, summary, amplification, 10-mark news report, 20-mark essay) and 30 marks for grammar MCQs (answer all 30).",
            summaryBn = "বাংলা ২য় পত্রে রচনামূলক ৭০ নম্বর (অনুচ্ছেদ, পত্র/দরখাস্ত, সারাংশ, ভাবসম্প্রসারণ, ১০ নম্বরের প্রতিবেদন, ২০ নম্বরের রচনা) এবং ব্যাকরণ অংশে ৩০টি MCQ (সবগুলোর উত্তর দিতে হবে)।",
            actionTipEn = "Master formal report layout (headline, dateline, objective body) to secure easy high marks.",
            actionTipBn = "প্রতিবেদনের শিরোনাম, তারিখ-স্থান ও বস্তুনিষ্ঠ ভাষা আয়ত্ত করলে সহজেই ভালো নম্বর ওঠে।"
        ),
        SscNewsItem(
            id = "news_ict_split",
            category = NewsCategory.SUBJECT_CHANGE,
            badgeEn = "Watch Notice",
            badgeBn = "নোটিশ দেখুন",
            titleEn = "ICT (50 Marks): Practical + Theory Alignment",
            titleBn = "আইসিটি (৫০ নম্বর): তত্ত্বীয় ও ব্যবহারিক",
            summaryEn = "ICT carries 50 total marks: 25 Theory + 25 Practical. Recent NCTB updates adjusted short-answer and MCQ weighting inside the 25-mark theory section (reported shifts from 15 MCQ + 10 short-answer toward expanded MCQ weighting).",
            summaryBn = "আইসিটি মোট ৫০ নম্বরের (তত্ত্বীয় ২৫ + ব্যবহারিক ২৫)। তত্ত্বীয় অংশে সংক্ষিপ্ত প্রশ্ন ও MCQ বণ্টন নিয়ে এনসিটিবির সর্বশেষ নির্দেশনা পরিবর্তিত হতে পারে।",
            actionTipEn = "Prepare both HTML/Spreadsheet concept MCQs AND concise definitions until your board prints the final model paper.",
            actionTipBn = "চূড়ান্ত নমুনা প্রশ্ন প্রকাশিত না হওয়া পর্যন্ত HTML, স্প্রেডশিট MCQ ও সংক্ষিপ্ত সংজ্ঞা দুটোই প্রস্তুত রাখো।"
        ),
        SscNewsItem(
            id = "news_finance",
            category = NewsCategory.SUBJECT_CHANGE,
            badgeEn = "Business",
            badgeBn = "ব্যবসায় শিক্ষা",
            titleEn = "Finance & Banking: 15 Short Questions Split",
            titleBn = "ফিন্যান্স ও ব্যাংকিং: সংক্ষিপ্ত প্রশ্ন বিভাজন",
            summaryEn = "Business Studies students face 15 short-answer questions divided across Finance and Banking sections (answer any 10) alongside CQ and MCQ sections.",
            summaryBn = "ব্যবসায় শিক্ষা বিভাগের ফিন্যান্স ও ব্যাংকিংয়ে ফিন্যান্স ও ব্যাংকিং অংশ মিলিয়ে ১৫টি সংক্ষিপ্ত প্রশ্ন থাকবে, যেখান থেকে ১০টির উত্তর দিতে হবে।",
            actionTipEn = "Practice TVM (PV/FV) formulas AND bank cheque/central bank definitions together.",
            actionTipBn = "অর্থের সময়মূল্য (PV/FV) অঙ্কের পাশাপাশি কেন্দ্রীয় ব্যাংক ও চেকের সংজ্ঞা ভালোভাবে পড়ো।"
        ),
        SscNewsItem(
            id = "news_result_sms",
            category = NewsCategory.RESULT_INFO,
            badgeEn = "Official",
            badgeBn = "সরকারি",
            titleEn = "Board Result Portals & SMS Format (16222)",
            titleBn = "ফলাফল পোর্টাল ও SMS কোড (16222)",
            summaryEn = "Check SSC results on educationboardresults.gov.bd or eboardresults.com, or SMS to 16222 using: SSC <3-LETTER BOARD CODE> <ROLL> <YEAR> (e.g., SSC DHA 123456 2027).",
            summaryBn = "ফলাফল জানতে ভিজিট করো educationboardresults.gov.bd অথবা eboardresults.com। SMS পদ্ধতি: SSC <বোর্ডের ৩ অক্ষরের কোড> <রোল> <সাল> লিখে পাঠাও 16222 নম্বরে।",
            actionTipEn = "Verify your board's exact 3-letter SMS code in the directory below (note: Chattogram uses CHI on SMS).",
            actionTipBn = "নিচের তালিকা থেকে নিজের বোর্ডের সঠিক SMS কোড দেখে রাখো (চট্টগ্রামের SMS কোড CHI)।"
        )
    )

    val marksPatterns: List<SscMarksPattern> = listOf(
        SscMarksPattern(
            id = "mp_science_prac",
            titleEn = "Practical Science Subjects",
            titleBn = "ব্যবহারিকযুক্ত বিজ্ঞান বিষয়",
            subjectsEn = "Physics, Chemistry, Biology, Higher Math",
            subjectsBn = "পদার্থবিজ্ঞান, রসায়ন, জীববিজ্ঞান, উচ্চতর গণিত",
            totalMarks = 100,
            cqMarks = 40,
            shortMarks = 10,
            mcqMarks = 25,
            practicalMarks = 25,
            noteEn = "Theory 75 + Practical 25 = 100",
            noteBn = "তত্ত্বীয় ৭৫ + ব্যবহারিক ২৫ = ১০০"
        ),
        SscMarksPattern(
            id = "mp_standard_theory",
            titleEn = "Standard 100-Mark Theory",
            titleBn = "সাধারণ ১০০ নম্বরের তত্ত্বীয়",
            subjectsEn = "General Math, Accounting, Finance, History, Civics, Economics, BGS",
            subjectsBn = "সাধারণ গণিত, হিসাববিজ্ঞান, ফিন্যান্স, ইতিহাস, পৌরনীতি, অর্থনীতি, বাবিপ",
            totalMarks = 100,
            cqMarks = 50,
            shortMarks = 20,
            mcqMarks = 30,
            practicalMarks = 0,
            noteEn = "CQ 5/8 (50) + Short 10/15 (20) + MCQ 30",
            noteBn = "CQ ৫/৮ (৫০) + সংক্ষিপ্ত ১০/১৫ (২০) + MCQ ৩০"
        ),
        SscMarksPattern(
            id = "mp_bangla2",
            titleEn = "Bangla 2nd Paper",
            titleBn = "বাংলা ২য় পত্র",
            subjectsEn = "Composition + Grammar MCQ",
            subjectsBn = "রচনামূলক + ব্যাকরণ MCQ",
            totalMarks = 100,
            cqMarks = 0,
            shortMarks = 70,
            mcqMarks = 30,
            practicalMarks = 0,
            noteEn = "Writing 70 (incl. 10-mark Report) + Grammar MCQ 30",
            noteBn = "রচনামূলক ৭০ (১০ নম্বরের প্রতিবেদনসহ) + MCQ ৩০"
        ),
        SscMarksPattern(
            id = "mp_ict",
            titleEn = "ICT (Half-Paper)",
            titleBn = "তথ্য ও যোগাযোগ প্রযুক্তি (ICT)",
            subjectsEn = "Theory 25 + Practical 25",
            subjectsBn = "তত্ত্বীয় ২৫ + ব্যবহারিক ২৫",
            totalMarks = 50,
            cqMarks = 0,
            shortMarks = 0,
            mcqMarks = 25,
            practicalMarks = 25,
            noteEn = "Total 50 — check latest NCTB notice for theory split",
            noteBn = "মোট ৫০ — তত্ত্বীয় অংশের চূড়ান্ত নোটিশ মিলিয়ে নেবে"
        )
    )

    val topicTrends: List<BoardTopicTrend> = listOf(
        BoardTopicTrend(
            id = "tr_phy_motion",
            subjectId = "phy",
            subjectTitleEn = "Physics",
            subjectTitleBn = "পদার্থবিজ্ঞান",
            groups = setOf(StudyGroup.SCIENCE),
            frequency = TopicFrequency.VERY_HIGH,
            chapterTitleEn = "Ch 2–4: Motion, Force & Work-Energy",
            chapterTitleBn = "অধ্যায় ২–৪: গতি, বল ও কাজ-শক্তি",
            boards = listOf(EducationBoard.DHAKA, EducationBoard.RAJSHAHI, EducationBoard.CHATTOGRAM, EducationBoard.CUMILLA),
            analysisEn = "Numerical CQs using v–t graphs, free-fall time, conservation of momentum, and kinetic/potential energy conversions appear almost every year across all boards.",
            analysisBn = "v–t লেখচিত্র, মুক্তভাবে পড়া বস্তু, ভরবেগের সংরক্ষণশীলতা এবং গতিশক্তি-বিভবশক্তির অঙ্ক প্রতি বছরই প্রায় সব বোর্ডে আসে।",
            strategyEn = "Master 10 core formulas and always double-check SI unit conversions (km/h → m/s, g → kg).",
            strategyBn = "মূল ১০টি সূত্র ও একক পরিবর্তন (km/h → m/s, গ্রাম → কেজি) ভালোভাবে ঝালাই করো।"
        ),
        BoardTopicTrend(
            id = "tr_phy_elec",
            subjectId = "phy",
            subjectTitleEn = "Physics",
            subjectTitleBn = "পদার্থবিজ্ঞান",
            groups = setOf(StudyGroup.SCIENCE),
            frequency = TopicFrequency.VERY_HIGH,
            chapterTitleEn = "Ch 8–9 & 11: Light & Current Electricity",
            chapterTitleBn = "অধ্যায় ৮–৯ ও ১১: আলো এবং চলবিদ্যুৎ",
            boards = listOf(EducationBoard.DHAKA, EducationBoard.DINAJPUR, EducationBoard.SYLHET, EducationBoard.JASHORE),
            analysisEn = "Mirror/lens ray diagrams and series-parallel resistor circuits with kWh bill math are staples for 4-mark (ঘ) evaluation questions.",
            analysisBn = "দর্পণ/লেন্সের রশ্মিচিত্র এবং শ্রেণি-সমান্তরাল বর্তনীর তুল্য রোধ ও বিদ্যুৎ বিল হিসাব প্রায় নিশ্চিত সৃজনশীল প্রশ্ন।",
            strategyEn = "Draw clean labeled circuit diagrams before simplifying parallel branches.",
            strategyBn = "তুল্য রোধ বের করার আগে সমান্তরাল শাখাগুলো পরিষ্কারভাবে চিহ্নিত করে অঙ্ক করো।"
        ),
        BoardTopicTrend(
            id = "tr_chem_mole",
            subjectId = "chem",
            subjectTitleEn = "Chemistry",
            subjectTitleBn = "রসায়ন",
            groups = setOf(StudyGroup.SCIENCE),
            frequency = TopicFrequency.VERY_HIGH,
            chapterTitleEn = "Ch 3–6: Atomic Model, Periodic Trends & Mole",
            chapterTitleBn = "অধ্যায় ৩–৬: পরমাণু, পর্যায় সারণি ও মোল",
            boards = listOf(EducationBoard.RAJSHAHI, EducationBoard.CUMILLA, EducationBoard.DHAKA, EducationBoard.MYMENSINGH),
            analysisEn = "Finding group/period from electron configuration, comparing atomic radius/electronegativity, and limiting reactant + percentage yield math dominate board CQs.",
            analysisBn = "ইলেকট্রন বিন্যাস থেকে পর্যায় ও গ্রুপ নির্ণয়, ব্যাসার্ধের তুলনা এবং লিমিটিং বিক্রিয়ক ও উৎপাদের শতকরা হার বোর্ডের সবচেয়ে পছন্দের প্রশ্ন।",
            strategyEn = "Memorize molar masses of H, C, N, O, Na, Cl, Ca, S to save exam time.",
            strategyBn = "সময় বাঁচাতে H, C, N, O, Na, Cl, Ca, S এর পারমাণবিক ভর মুখস্থ রাখো।"
        ),
        BoardTopicTrend(
            id = "tr_math_core",
            subjectId = "math",
            subjectTitleEn = "General Math",
            subjectTitleBn = "সাধারণ গণিত",
            groups = setOf(StudyGroup.SCIENCE, StudyGroup.BUSINESS, StudyGroup.HUMANITIES),
            frequency = TopicFrequency.VERY_HIGH,
            chapterTitleEn = "Ch 3, 8, 9–10, 13 & 17 (Statistics)",
            chapterTitleBn = "অধ্যায় ৩, ৮, ৯–১০, ১৩ ও ১৭ (পরিসংখ্যান)",
            boards = listOf(EducationBoard.DHAKA, EducationBoard.JASHORE, EducationBoard.BARISHAL, EducationBoard.CHATTOGRAM),
            analysisEn = "Algebraic identity proofs (x³ ± 1/x³), Circle theorems, Trigonometry + Distance/Elevation, AP/GP Series, and Statistics (Ogive/Median/Mode) anchor the CQ paper.",
            analysisBn = "বীজগাণিতিক রাশি, বৃত্তের উপপাদ্য, ত্রিকোণমিতি ও উচ্চতা, সসীম ধারা এবং পরিসংখ্যান (অজিভ রেখা/মধ্যক/প্রচুরক) প্রায় নিশ্চিত CQ।",
            strategyEn = "Secure Statistics first for guaranteed clean marks, then tackle Trigonometry & Algebra.",
            strategyBn = "সহজে পূর্ণ নম্বর পেতে প্রথমে পরিসংখ্যান ও ত্রিকোণমিতির উত্তর নিশ্চিত করো।"
        ),
        BoardTopicTrend(
            id = "tr_bio_physio",
            subjectId = "bio",
            subjectTitleEn = "Biology",
            subjectTitleBn = "জীববিজ্ঞান",
            groups = setOf(StudyGroup.SCIENCE),
            frequency = TopicFrequency.HIGH,
            chapterTitleEn = "Ch 4, 6 & 8: Bioenergetics, Heart & Nephron",
            chapterTitleBn = "অধ্যায় ৪, ৬ ও ৮: জীবশক্তি, হৃৎপিণ্ড ও নেফ্রন",
            boards = listOf(EducationBoard.DHAKA, EducationBoard.SYLHET, EducationBoard.CHATTOGRAM, EducationBoard.DINAJPUR),
            analysisEn = "Photosynthesis vs. Respiration ATP yield, cardiac cycle, xylem/phloem transport, and labeled Nephron diagrams repeat heavily.",
            analysisBn = "সালোকসংশ্লেষণ ও শ্বসনের ATP, হৃৎপিণ্ডের রক্ত সঞ্চালন, জাইলেম-ফ্লোয়েম পরিবহন এবং নেফ্রনের চিহ্নিত চিত্র বারবার আসে।",
            strategyEn = "Practice neat pencil-labeled diagrams (Heart, Nephron, Mitochondrion) — diagrams boost (গ/ঘ) scores.",
            strategyBn = "হৃৎপিণ্ড, নেফ্রন ও মাইটোকন্ড্রিয়ার পরিষ্কার চিহ্নিত চিত্র অনুশীলন করলে গ/ঘ প্রশ্নে বেশি নম্বর ওঠে।"
        ),
        BoardTopicTrend(
            id = "tr_ict_html",
            subjectId = "ict",
            subjectTitleEn = "ICT",
            subjectTitleBn = "আইসিটি",
            groups = setOf(StudyGroup.SCIENCE, StudyGroup.BUSINESS, StudyGroup.HUMANITIES),
            frequency = TopicFrequency.HIGH,
            chapterTitleEn = "Ch 1, 2, 4 & 5: e-Gov, Security, HTML & Excel",
            chapterTitleBn = "অধ্যায় ১, ২, ৪ ও ৫: ই-গভর্ন্যান্স, নিরাপত্তা, HTML ও এক্সেল",
            boards = listOf(EducationBoard.MYMENSINGH, EducationBoard.DHAKA, EducationBoard.RAJSHAHI, EducationBoard.BARISHAL),
            analysisEn = "Board MCQs test virus/malware safety, HTML table tags (<table>, <tr>, <td>, rowspan/colspan), and MS Excel formulas (=SUM, =AVERAGE).",
            analysisBn = "ভাইরাস/ম্যালওয়্যার নিরাপত্তা, HTML টেবিল ট্যাগ (rowspan/colspan) এবং এক্সেল ফর্মুলা থেকে সবচেয়ে বেশি MCQ আসে।",
            strategyEn = "Watch out for syntax traps like missing closing tags or wrong attribute spellings.",
            strategyBn = "ক্লোজিং ট্যাগ (</tr>, </table>) ও বানান ভুলের ফাঁদ সম্পর্কে সতর্ক থাকো।"
        ),
        BoardTopicTrend(
            id = "tr_acc_fs",
            subjectId = "acc",
            subjectTitleEn = "Accounting",
            subjectTitleBn = "হিসাববিজ্ঞান",
            groups = setOf(StudyGroup.BUSINESS),
            frequency = TopicFrequency.VERY_HIGH,
            chapterTitleEn = "Ch 2, 6 & 10: Equation, Journal & Financial Statements",
            chapterTitleBn = "অধ্যায় ২, ৬ ও ১০: সমীকরণ, জাবেদা ও আর্থিক বিবরণী",
            boards = listOf(EducationBoard.DHAKA, EducationBoard.CUMILLA, EducationBoard.RAJSHAHI, EducationBoard.CHATTOGRAM),
            analysisEn = "Financial Statements with adjustments (prepaid expense, depreciation, bad debt) and A = L + E equation analysis are guaranteed staples.",
            analysisBn = "সমন্বয়সহ আর্থিক বিবরণী (অগ্রিম খরচ, অবচয়, কুঋণ) এবং A = L + E সমীকরণ বিশ্লেষণ প্রায় প্রতিটি বোর্ডেই বাধ্যতামূলক থাকে।",
            strategyEn = "Verify Trial Balance column totals match before moving to adjustments.",
            strategyBn = "সমন্বয় করার আগে রেওয়ামিলের ডেবিট-ক্রেডিট যোগফল মিলিয়ে নাও।"
        ),
        BoardTopicTrend(
            id = "tr_fin_tvm",
            subjectId = "fin",
            subjectTitleEn = "Finance & Banking",
            subjectTitleBn = "ফিন্যান্স ও ব্যাংকিং",
            groups = setOf(StudyGroup.BUSINESS),
            frequency = TopicFrequency.VERY_HIGH,
            chapterTitleEn = "Ch 3–5 & 9–11: TVM, PBP, Risk & Central Bank",
            chapterTitleBn = "অধ্যায় ৩–৫ ও ৯–১১: অর্থের সময়মূল্য, PBP ও ব্যাংকিং",
            boards = listOf(EducationBoard.CUMILLA, EducationBoard.JASHORE, EducationBoard.DHAKA, EducationBoard.SYLHET),
            analysisEn = "Present/Future value with semi-annual compounding, Payback Period decisions, and standard deviation risk math pair with Central Bank theory.",
            analysisBn = "অর্ধবার্ষিক চক্রবৃদ্ধিতে PV/FV, পে-ব্যাক সময় এবং আদর্শ বিচ্যুতির অঙ্কের সাথে কেন্দ্রীয় ব্যাংকের কার্যাবলি বারবার আসে।",
            strategyEn = "Use exact decimal exponents (e.g., 1.05⁶) carefully on your scientific calculator.",
            strategyBn = "ক্যালকুলেটরে দশমিক ঘাত (যেমন 1.05⁶) হিসাব করার সময় ব্র্যাকেট ব্যবহার করো।"
        ),
        BoardTopicTrend(
            id = "tr_hum_core",
            subjectId = "econ",
            subjectTitleEn = "Economics / Humanities",
            subjectTitleBn = "অর্থনীতি / মানবিক",
            groups = setOf(StudyGroup.HUMANITIES),
            frequency = TopicFrequency.HIGH,
            chapterTitleEn = "Demand-Supply Equilibrium, 1952–1971 & State Organs",
            chapterTitleBn = "চাহিদা-জোগান ভারসাম্য, ১৯৫২–১৯৭১ ও রাষ্ট্রের অঙ্গ",
            boards = listOf(EducationBoard.RAJSHAHI, EducationBoard.DINAJPUR, EducationBoard.BARISHAL, EducationBoard.DHAKA),
            analysisEn = "Demand-supply schedule graphs (Econ), Language Movement to Liberation War chronology (History), and Legislature/Executive/Judiciary powers (Civics) dominate.",
            analysisBn = "চাহিদা-জোগান লেখচিত্র (অর্থনীতি), ১৯৫২–১৯৭১ ধারাবাহিক ইতিহাস এবং আইন-শাসন-বিচার বিভাগের ক্ষমতা (পৌরনীতি) প্রধান।",
            strategyEn = "Always sketch labeled axes (P on Y-axis, Q on X-axis) for Economics graphs.",
            strategyBn = "অর্থনীতির চিত্রে সর্বদা Y-অক্ষে দাম (P) এবং X-অক্ষে পরিমাণ (Q) পরিষ্কারভাবে চিহ্নিত করো।"
        ),
        BoardTopicTrend(
            id = "tr_bn_en",
            subjectId = "bn1",
            subjectTitleEn = "Bangla & English",
            subjectTitleBn = "বাংলা ও ইংরেজি",
            groups = setOf(StudyGroup.SCIENCE, StudyGroup.BUSINESS, StudyGroup.HUMANITIES),
            frequency = TopicFrequency.HIGH,
            chapterTitleEn = "Aparichita, Kopotaksho, Report & Grammar Traps",
            chapterTitleBn = "অপরিচিতা, কপোতাক্ষ, প্রতিবেদন ও ব্যাকরণ",
            boards = listOf(EducationBoard.ALL),
            analysisEn = "Prose/poetry themes (Tagore, Nazrul, Bangabandhu) in Bangla 1st, grammar rules (Right Forms of Verbs, Passive, Narration) in English 2nd, and Report Writing (Bangla 2nd) lead scoring.",
            analysisBn = "বাংলা ১মে গদ্য-পদ্যের মূলভাব, ইংরেজি ২য়ে Right Forms of Verbs/Voice/Narration এবং বাংলা ২য়ে প্রতিবেদন প্রণয়ন সবচেয়ে গুরুত্বপূর্ণ।",
            strategyEn = "Watch subject-verb agreement ('neither...nor') and imperative passive ('Let ... be + V3').",
            strategyBn = "'neither...nor' ও আদেশসূচক বাক্যের passive ('Let...be+V3') নিয়ম ভালোভাবে মনে রাখো।"
        )
    )

    val boardDirectory: List<EducationBoardDirectoryItem> = listOf(
        EducationBoardDirectoryItem(EducationBoard.DHAKA, "Dhaka, Gazipur, Narayanganj, Tangail, Kishoreganj, Narsingdi...", "ঢাকা, গাজীপুর, নারায়ণগঞ্জ, টাঙ্গাইল, কিশোরগঞ্জ, নরসিংদী...", "DHA"),
        EducationBoardDirectoryItem(EducationBoard.RAJSHAHI, "Rajshahi, Bogura, Pabna, Sirajganj, Natore, Naogaon...", "রাজশাহী, বগুড়া, পাবনা, সিরাজগঞ্জ, নাটোর, নওগাঁ...", "RAJ"),
        EducationBoardDirectoryItem(EducationBoard.CHATTOGRAM, "Chattogram, Cox's Bazar, Rangamati, Bandarban, Khagrachhari", "চট্টগ্রাম, কক্সবাজার, রাঙামাটি, বান্দরবান, খাগড়াছড়ি", "CHI"),
        EducationBoardDirectoryItem(EducationBoard.CUMILLA, "Cumilla, Noakhali, Feni, Chandpur, Brahmanbaria, Lakshmipur", "কুমিল্লা, নোয়াখালী, ফেনী, চাঁদপুর, ব্রাহ্মণবাড়িয়া, লক্ষ্মীপুর", "COM"),
        EducationBoardDirectoryItem(EducationBoard.JASHORE, "Jashore, Khulna, Satkhira, Kushtia, Jhenaidah, Magura...", "যশোর, খুলনা, সাতক্ষীরা, কুষ্টিয়া, ঝিনাইদহ, মাগুরা...", "JES"),
        EducationBoardDirectoryItem(EducationBoard.SYLHET, "Sylhet, Moulvibazar, Habiganj, Sunamganj", "সিলেট, মৌলভীবাজার, হবিগঞ্জ, সুনামগঞ্জ", "SYL"),
        EducationBoardDirectoryItem(EducationBoard.BARISHAL, "Barishal, Patuakhali, Pirojpur, Bhola, Barguna, Jhalokati", "বরিশাল, পটুয়াখালী, পিরোজপুর, ভোলা, বরগুনা, ঝালকাঠি", "BAR"),
        EducationBoardDirectoryItem(EducationBoard.DINAJPUR, "Dinajpur, Rangpur, Gaibandha, Kurigram, Nilphamari...", "দিনাজপুর, রংপুর, গাইবান্ধা, কুড়িগ্রাম, নীলফামারী...", "DIN"),
        EducationBoardDirectoryItem(EducationBoard.MYMENSINGH, "Mymensingh, Jamalpur, Netrokona, Sherpur", "ময়মনসিংহ, জামালপুর, নেত্রকোণা, শেরপুর", "MYM")
    )

    fun marksPatternForSubject(subjectId: String): SscMarksPattern = when (subjectId) {
        "phy", "chem", "bio", "hmath" -> marksPatterns[0]
        "bn2" -> marksPatterns[2]
        "ict" -> marksPatterns[3]
        else -> marksPatterns[1]
    }
}
