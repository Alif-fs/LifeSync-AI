package com.example.data.study

/**
 * Compulsory subjects for Bangladesh NCTB Class 9–10 (SSC 2027 revised group-based curriculum).
 * All titles, revision notes, formulas/rules, and practice MCQs are bilingual (English & Bengali).
 */
internal object SscCurriculumCoreData {

    private val ALL_GROUPS = setOf(StudyGroup.SCIENCE, StudyGroup.BUSINESS, StudyGroup.HUMANITIES)

    val subjects: List<StudySubject> = listOf(
        StudySubject(
            id = "bn1",
            code = "101",
            titleEn = "Bangla 1st Paper",
            titleBn = "বাংলা ১ম পত্র",
            subtitleEn = "Literature & Co-reader",
            subtitleBn = "বাংলা সাহিত্য ও সহপাঠ",
            category = StudyCategory.COMPULSORY,
            groups = ALL_GROUPS,
            chapters = listOf(
                StudyChapter(
                    id = "bn1_c1",
                    number = 1,
                    titleEn = "Prose: Shubha & Boi Pora",
                    titleBn = "গদ্য: সুভা ও বই পড়া",
                    summaryEn = "Core character analysis, social empathy, and the value of self-motivated reading.",
                    summaryBn = "চরিত্র বিশ্লেষণ, মানবিক সহানুভূতি এবং স্বশিক্ষিত হওয়ার জন্য বই পড়ার গুরুত্ব।",
                    keyNotesEn = listOf(
                        "Shubha (Rabindranath Tagore): Expresses silent emotion through nature and animals.",
                        "Boi Pora (Pramatha Chowdhury): True education comes from voluntary reading, not rote notes.",
                        "Compare narrator tone and literary imagery in both prose pieces."
                    ),
                    keyNotesBn = listOf(
                        "সুভা (রবীন্দ্রনাথ ঠাকুর): প্রকৃতি ও প্রাণীর সাথে নির্বাক কিশোরীর মমতার সম্পর্ক।",
                        "বই পড়া (প্রমথ চৌধুরী): প্রকৃত শিক্ষা অর্জনে আনন্দদায়ক ও স্বতঃস্ফূর্ত পাঠের গুরুত্ব।",
                        "সৃজনশীল উত্তরে লেখকের মূল বক্তব্য ও উদ্ধৃতি যুক্ত করুন।"
                    ),
                    mcqs = listOf(
                        StudyMcq(
                            id = "bn1_c1_q1",
                            questionEn = "Who wrote the essay 'Boi Pora'?",
                            questionBn = "'বই পড়া' প্রবন্ধটির রচয়িতা কে?",
                            optionsEn = listOf("Rabindranath Tagore", "Pramatha Chowdhury", "Kazi Nazrul Islam", "Sharat Chandra"),
                            optionsBn = listOf("রবীন্দ্রনাথ ঠাকুর", "প্রমথ চৌধুরী", "কাজী নজরুল ইসলাম", "শরৎচন্দ্র চট্টোপাধ্যায়"),
                            correctIndex = 1,
                            explanationEn = "Pramatha Chowdhury wrote 'Boi Pora' to promote independent reading.",
                            explanationBn = "স্বশিক্ষিত হওয়ার উদ্দেশ্যে 'বই পড়া' প্রবন্ধটি প্রমথ চৌধুরী রচনা করেন।"
                        )
                    )
                ),
                StudyChapter(
                    id = "bn1_c2",
                    number = 2,
                    titleEn = "Poetry: Bangabani & Kobatakkha Nad",
                    titleBn = "কবিতা: বঙ্গবাণী ও কপোতাক্ষ নদ",
                    summaryEn = "Love for the mother tongue and nostalgic sonnet structure.",
                    summaryBn = "মাতৃভাষার প্রতি ভালোবাসা ও চতুর্দশপদী কবিতার (সনেট) গঠন।",
                    keyNotesEn = listOf(
                        "Bangabani (Abdul Hakim): Respects every language while honoring Bengali as mother tongue.",
                        "Kobatakkha Nad (Michael Madhusudan Dutt): 14-line sonnet with octave (8) & sestet (6).",
                        "Rhyme scheme practice: Ka-Kha-Ka-Kha for the first 8 lines."
                    ),
                    keyNotesBn = listOf(
                        "বঙ্গবাণী (আবদুল হাকিম): মাতৃভাষা বাংলার প্রতি গভীর শ্রদ্ধা ও সকল ভাষার সম্মান।",
                        "কপোতাক্ষ নদ (মাইকেল মধুসূদন দত্ত): ১৪ চরণের সনেট; অষ্টক (ভাবের প্রবর্তনা) ও ষটক (পরিণতি)।",
                        "মিলবিন্যাস ও মাত্রাবৃত্ত/অক্ষরবৃত্ত ছন্দের বৈশিষ্ট্য মনে রাখুন।"
                    ),
                    formulasEn = listOf("Sonnet = 14 lines (8 Octave + 6 Sestet), 14 syllables per line"),
                    formulasBn = listOf("চতুর্দশপদী কবিতা = ১৪ চরণ (অষ্টক ৮ + ষটক ৬), প্রতি চরণে ১৪ মাত্রা"),
                    mcqs = listOf(
                        StudyMcq(
                            id = "bn1_c2_q1",
                            questionEn = "How many lines are in a traditional sonnet like 'Kobatakkha Nad'?",
                            questionBn = "'কপোতাক্ষ নদ' এর মতো চতুর্দশপদী কবিতায় মোট কয়টি চরণ থাকে?",
                            optionsEn = listOf("10", "12", "14", "16"),
                            optionsBn = listOf("১০টি", "১২টি", "১৪টি", "১৬টি"),
                            correctIndex = 2,
                            explanationEn = "A sonnet consists of exactly 14 lines divided into 8 and 6.",
                            explanationBn = "চতুর্দশপদী কবিতায় মোট ১৪টি চরণ থাকে (৮ + ৬)।"
                        )
                    )
                ),
                StudyChapter(
                    id = "bn1_c3",
                    number = 3,
                    titleEn = "Co-reader: Kaktarua & Bahipir",
                    titleBn = "সহপাঠ: কাকতাড়ুয়া ও বহিপীর",
                    summaryEn = "Liberation War novel and classic social play.",
                    summaryBn = "মুক্তিযুদ্ধভিত্তিক উপন্যাস ও সামাজিক নাটকের মূল চরিত্র।",
                    keyNotesEn = listOf(
                        "Kaktarua (Selina Hossain): Budha's courage during the 1971 Liberation War.",
                        "Bahipir (Syed Waliullah): Conflict between old superstition and Tahera's free spirit.",
                        "Memorize key dialogues and turning points for Creative Questions (CQ)."
                    ),
                    keyNotesBn = listOf(
                        "কাকতাড়ুয়া (সেলিনা হোসেন): ১৯৭১-এর মুক্তিযুদ্ধে কিশোর বুধার সাহসিকতা ও প্রতিরোধ।",
                        "বহিপীর (সৈয়দ ওয়ালীউল্লাহ): কুসংস্কারের বিরুদ্ধে তাহেরার প্রতিবাদ ও মানবিক চেতনা।",
                        "সৃজনশীল প্রশ্নের জন্য গুরুত্বপূর্ণ সংলাপ ও ঘটনার ক্রম মনে রাখুন।"
                    )
                )
            )
        ),
        StudySubject(
            id = "bn2",
            code = "102",
            titleEn = "Bangla 2nd Paper",
            titleBn = "বাংলা ২য় পত্র",
            subtitleEn = "Grammar & Composition",
            subtitleBn = "বাংলা ভাষার ব্যাকরণ ও নির্মিতি",
            category = StudyCategory.COMPULSORY,
            groups = ALL_GROUPS,
            chapters = listOf(
                StudyChapter(
                    id = "bn2_c1",
                    number = 1,
                    titleEn = "Phonetics, Sandhi & Spelling",
                    titleBn = "ধ্বনিতত্ত্ব, সন্ধি ও বানানবিধি",
                    summaryEn = "Vowel/consonant rules, joining rules, and N-tva / S-tva bidhan.",
                    summaryBn = "স্বর ও ব্যঞ্জনসন্ধির নিয়ম, ণ-ত্ব ও ষ-ত্ব বিধান।",
                    keyNotesEn = listOf(
                        "Sandhi joins adjacent sounds (e.g., বিদ্যা + আলয় = বিদ্যালয়).",
                        "N-tva (ণ) applies mainly to Sanskrit-origin (Tatsama) words.",
                        "Practice 20 high-frequency spelling exceptions every week."
                    ),
                    keyNotesBn = listOf(
                        "সন্নিহিত দুটি ধ্বনির মিলনকে সন্ধি বলে (যেমন: বিদ্যা + আলয় = বিদ্যালয়)।",
                        "ণ-ত্ব ও ষ-ত্ব বিধান কেবল তৎসম শব্দে প্রযোজ্য।",
                        "বিদেশি ও তদ্ভব শব্দে সাধারণত 'ণ' ও 'ষ' বসে না।"
                    )
                ),
                StudyChapter(
                    id = "bn2_c2",
                    number = 2,
                    titleEn = "Parts of Speech, Karok & Samas",
                    titleBn = "পদ প্রকরণ, কারক ও সমাস",
                    summaryEn = "Word classes, verb-noun relations, and compound word types.",
                    summaryBn = "পদের শ্রেণিবিভাগ, ছয় প্রকার কারক ও সমাসের ধরন।",
                    keyNotesEn = listOf(
                        "6 types of Karok: Karta, Karma, Karan, Sampradan, Apadan, Adhikaran.",
                        "Main Samas: Dwandwa, Karmadharay, Tatpurush, Bahubrihi, Dwigu, Avyayibhav."
                    ),
                    keyNotesBn = listOf(
                        "ক্রিয়াপদের সাথে নামপদের সম্পর্ককে কারক বলে (মোট ৬ প্রকার)।",
                        "প্রধান সমাস: দ্বন্দ্ব, কর্মধারয়, তৎপুরুষ, বহুব্রীহি, দ্বিগু ও অব্যয়ীভাব।"
                    )
                ),
                StudyChapter(
                    id = "bn2_c3",
                    number = 3,
                    titleEn = "Composition: Essay, Application & Report",
                    titleBn = "নির্মিতি: রচনা, আবেদনপত্র ও প্রতিবেদন",
                    summaryEn = "High-scoring board formats for writing section.",
                    summaryBn = "বোর্ড পরীক্ষায় পূর্ণ নম্বরের জন্য সঠিক ফরম্যাট।",
                    keyNotesEn = listOf(
                        "News report must include headline, reporter name, place, and date.",
                        "Use clear subheadings for essays (Introduction, Body Points, Conclusion).",
                        "Keep official applications concise inside one clean page."
                    ),
                    keyNotesBn = listOf(
                        "প্রতিবেদনে শিরোনাম, তারিখ, স্থান ও প্রতিবেদকের তথ্য স্পষ্টভাবে লিখুন।",
                        "রচনায় ভূমিকা, উপশিরোনামসহ মূল বক্তব্য ও উপসংহার সাজিয়ে লিখুন।",
                        "আবেদনপত্র এক পৃষ্ঠার মধ্যে পরিষ্কারভাবে শেষ করা উত্তম।"
                    )
                )
            )
        ),
        StudySubject(
            id = "en1",
            code = "107",
            titleEn = "English 1st Paper",
            titleBn = "ইংরেজি ১ম পত্র",
            subtitleEn = "English For Today",
            subtitleBn = "English For Today",
            category = StudyCategory.COMPULSORY,
            groups = ALL_GROUPS,
            chapters = listOf(
                StudyChapter(
                    id = "en1_c1",
                    number = 1,
                    titleEn = "Reading Comprehension & Cloze Tests",
                    titleBn = "রিডিং প্যাসেজ ও ক্লোজ টেস্ট",
                    summaryEn = "Seen/unseen passage strategies, MCQ inference, and gap filling.",
                    summaryBn = "সিন/আনসিন প্যাসেজ সমাধান, এমসিকিউ ও শূন্যস্থান পূরণ।",
                    keyNotesEn = listOf(
                        "Skim the passage first to grasp the main theme before checking options.",
                        "Match tense and part of speech when solving Cloze Tests with/without clues.",
                        "For information transfer tables, copy exact years, numbers, and names."
                    ),
                    keyNotesBn = listOf(
                        "উত্তর খোঁজার আগে পুরো প্যাসেজ একবার পড়ে মূল ভাব বুঝে নিন।",
                        "শূন্যস্থান পূরণে বাক্যের Tense ও Parts of Speech মিলিয়ে নিন।",
                        "ইনফরমেশন ট্রান্সফার টেবিলে সঠিক সাল, সংখ্যা ও নাম লিখুন।"
                    )
                ),
                StudyChapter(
                    id = "en1_c2",
                    number = 2,
                    titleEn = "Rearranging, Graph/Chart & Writing",
                    titleBn = "রি-অ্যারেঞ্জ, গ্রাফ-চার্ট ও রাইটিং",
                    summaryEn = "Story completion, dialogue, email/letter, and data description.",
                    summaryBn = "গল্প লেখা, ডায়ালগ, ইমেইল/চিঠি ও গ্রাফ-চার্ট বর্ণনা।",
                    keyNotesEn = listOf(
                        "Graph/Chart structure: Overview → Highest/Lowest → Trend comparison → Summary.",
                        "Use clear transition words: initially, steadily, rose sharply, remained stable.",
                        "Keep paragraphs to one unified topic sentence plus 5–7 supporting lines."
                    ),
                    keyNotesBn = listOf(
                        "গ্রাফ/চার্টে শুরুতে বিষয়বস্তু, এরপর সর্বোচ্চ-সর্বনিম্ন ও তুলনা লিখুন।",
                        "Paragraph-এ একটি স্পষ্ট Topic Sentence ও সহায়ক বাক্য ব্যবহার করুন।"
                    )
                )
            )
        ),
        StudySubject(
            id = "en2",
            code = "108",
            titleEn = "English 2nd Paper",
            titleBn = "ইংরেজি ২য় পত্র",
            subtitleEn = "Grammar & Composition",
            subtitleBn = "ইংরেজি ব্যাকরণ ও কম্পোজিশন",
            category = StudyCategory.COMPULSORY,
            groups = ALL_GROUPS,
            chapters = listOf(
                StudyChapter(
                    id = "en2_c1",
                    number = 1,
                    titleEn = "Right Form of Verbs & Tense",
                    titleBn = "Right Form of Verbs ও Tense",
                    summaryEn = "Subject-verb agreement, conditional forms, and tense markers.",
                    summaryBn = "Subject-Verb agreement, Conditionals ও Tense-এর নিয়ম।",
                    keyNotesEn = listOf(
                        "Time markers: 'already/yet/just' → Present Perfect; 'yesterday/ago' → Past Simple.",
                        "Conditional types: Zero, 1st (If + V1, will + V1), 2nd (If + V2, would + V1), 3rd.",
                        "After 'to' use base verb, except phrases like 'look forward to + V-ing'."
                    ),
                    keyNotesBn = listOf(
                        "already, yet, just থাকলে Present Perfect; yesterday, ago থাকলে Past Simple।",
                        "Conditional: 1st (If+V1 → will+V1), 2nd (If+V2 → would+V1), 3rd (If+had+V3 → would have+V3)।"
                    ),
                    formulasEn = listOf(
                        "1st Cond: If + Present Simple → will + V1",
                        "2nd Cond: If + Past Simple → would + V1",
                        "3rd Cond: If + had + V3 → would have + V3"
                    ),
                    formulasBn = listOf(
                        "1st Cond: If + Present Simple → will + V1",
                        "2nd Cond: If + Past Simple → would + V1",
                        "3rd Cond: If + had + V3 → would have + V3"
                    ),
                    mcqs = listOf(
                        StudyMcq(
                            id = "en2_c1_q1",
                            questionEn = "If I had studied harder, I ___ the exam easily.",
                            questionBn = "If I had studied harder, I ___ the exam easily.",
                            optionsEn = listOf("will pass", "would pass", "would have passed", "passed"),
                            optionsBn = listOf("will pass", "would pass", "would have passed", "passed"),
                            correctIndex = 2,
                            explanationEn = "3rd Conditional uses 'would have + past participle (V3)'.",
                            explanationBn = "এটি 3rd Conditional, তাই 'would have + V3' বসবে।"
                        )
                    )
                ),
                StudyChapter(
                    id = "en2_c2",
                    number = 2,
                    titleEn = "Transformation, Voice & Narration",
                    titleBn = "Transformation, Voice ও Narration",
                    summaryEn = "Active/Passive, Direct/Indirect speech, and sentence conversions.",
                    summaryBn = "বাচ্য পরিবর্তন, উক্তি পরিবর্তন ও বাক্য রূপান্তর।",
                    keyNotesEn = listOf(
                        "Passive structure: Object becomes Subject + be verb + V3 + by + Agent.",
                        "Narration backshifts tense when reporting verb is in past tense.",
                        "Pronoun and time words change: now → then, today → that day, tomorrow → the next day."
                    ),
                    keyNotesBn = listOf(
                        "Passive: Object → Subject + auxiliary/be + V3 + by + Agent।",
                        "Reporting verb past tense হলে Reported speech-এর tense পেছনে চলে যায়।",
                        "now → then, today → that day, tomorrow → the next day।"
                    )
                ),
                StudyChapter(
                    id = "en2_c3",
                    number = 3,
                    titleEn = "Modifiers, Connectors & Tag Questions",
                    titleBn = "Connectors, Tag Questions ও Punctuation",
                    summaryEn = "Quick high-scoring grammar rules for SSC 2027.",
                    summaryBn = "এসএসসি পরীক্ষার দ্রুত নম্বর তোলার ব্যাকরণ নিয়ম।",
                    keyNotesEn = listOf(
                        "Positive statement → Negative tag; Negative statement → Positive tag.",
                        "Words like 'hardly, seldom, rarely, barely' carry negative meaning.",
                        "Use connectors logically: contrast (however/although), cause (because), result (therefore)."
                    ),
                    keyNotesBn = listOf(
                        "হাঁ-বোধক বাক্যে না-বোধক ট্যাগ এবং না-বোধক বাক্যে হাঁ-বোধক ট্যাগ বসে।",
                        "hardly, seldom, rarely, barely থাকলে বাক্যটি নেগেটিভ হিসেবে গণ্য হয়।"
                    )
                )
            )
        ),
        StudySubject(
            id = "math",
            code = "109",
            titleEn = "Mathematics",
            titleBn = "সাধারণ গণিত",
            subtitleEn = "Algebra, Geometry, Trigonometry & Stats",
            subtitleBn = "বীজগণিত, জ্যামিতি, ত্রিকোণমিতি ও পরিসংখ্যান",
            category = StudyCategory.COMPULSORY,
            groups = ALL_GROUPS,
            chapters = listOf(
                StudyChapter(
                    id = "math_c1",
                    number = 1,
                    titleEn = "Real Numbers, Sets & Functions",
                    titleBn = "বাস্তব সংখ্যা, সেট ও ফাংশন",
                    summaryEn = "Rational/irrational numbers, set operations, domain and range.",
                    summaryBn = "মূলদ-অমূলদ সংখ্যা, সেট প্রক্রিয়া, ডোমেন ও রেঞ্জ।",
                    keyNotesEn = listOf(
                        "Prove √2, √3, √5 are irrational by contradiction method.",
                        "De Morgan's Laws: (A ∪ B)' = A' ∩ B' and (A ∩ B)' = A' ∪ B'.",
                        "Every function is a relation, where each input has exactly one output."
                    ),
                    keyNotesBn = listOf(
                        "বিপরীত অনুমান পদ্ধতিতে √2, √3, √5 অমূলদ সংখ্যা প্রমাণ অনুশীলন করুন।",
                        "ডি-মরগ্যান সূত্র: (A ∪ B)' = A' ∩ B' এবং (A ∩ B)' = A' ∪ B'।"
                    ),
                    formulasEn = listOf(
                        "n(A ∪ B) = n(A) + n(B) − n(A ∩ B)",
                        "Power set elements: n(P(A)) = 2^n"
                    ),
                    formulasBn = listOf(
                        "n(A ∪ B) = n(A) + n(B) − n(A ∩ B)",
                        "শক্তি সেটের উপাদান সংখ্যা: n(P(A)) = 2^n"
                    )
                ),
                StudyChapter(
                    id = "math_c2",
                    number = 2,
                    titleEn = "Algebraic Expressions, Exponents & Logs",
                    titleBn = "বীজগাণিতিক রাশি, সূচক ও লগারিদম",
                    summaryEn = "Core identities, factorization, indices, and log laws.",
                    summaryBn = "মান নির্ণয়ের সূত্র, উৎপাদক, সূচক ও লগের সূত্র।",
                    keyNotesEn = listOf(
                        "Master (a+b)², (a−b)², a³+b³, and a³−b³ transformations for CQ.",
                        "Logarithm base must be positive and not equal to 1."
                    ),
                    keyNotesBn = listOf(
                        "সৃজনশীল প্রশ্নের জন্য বর্গ ও ঘন নির্ণয়ের অনুসিদ্ধান্তগুলো ভালোভাবে মনে রাখুন।",
                        "লগারিদমের ভিত্তি সর্বদা ধনাত্মক এবং ১ ব্যতীত অন্য সংখ্যা হতে হয়।"
                    ),
                    formulasEn = listOf(
                        "a² + b² = (a+b)² − 2ab = (a−b)² + 2ab",
                        "a³ + b³ = (a+b)³ − 3ab(a+b)",
                        "log_a(MN) = log_a(M) + log_a(N), log_a(M^k) = k·log_a(M)"
                    ),
                    formulasBn = listOf(
                        "a² + b² = (a+b)² − 2ab = (a−b)² + 2ab",
                        "a³ + b³ = (a+b)³ − 3ab(a+b)",
                        "log_a(MN) = log_a(M) + log_a(N), log_a(M^k) = k·log_a(M)"
                    )
                ),
                StudyChapter(
                    id = "math_c3",
                    number = 3,
                    titleEn = "Trigonometric Ratios & Distances",
                    titleBn = "ত্রিকোণমিতিক অনুপাত ও দূরত্ব-উচ্চতা",
                    summaryEn = "Identities, standard angles (0°–90°), elevation/depression.",
                    summaryBn = "ত্রিকোণমিতিক অভেদ, নির্দিষ্ট কোণের মান ও উন্নতি-অবনতি কোণ।",
                    keyNotesEn = listOf(
                        "Always sketch the right triangle and mark angle of elevation/depression clearly.",
                        "Use tanθ = Opposite / Adjacent for most tower & tree height problems."
                    ),
                    keyNotesBn = listOf(
                        "দূরত্ব ও উচ্চতার অঙ্কে চিত্র এঁকে উন্নতি ও অবনতি কোণ চিহ্নিত করুন।",
                        "উচ্চতা ও ছায়া নির্ণয়ে বেশিরভাগ ক্ষেত্রে tanθ = লম্ব / ভূমি ব্যবহৃত হয়।"
                    ),
                    formulasEn = listOf(
                        "sin²θ + cos²θ = 1",
                        "1 + tan²θ = sec²θ  |  1 + cot²θ = cosec²θ",
                        "sin30° = 1/2, sin45° = 1/√2, sin60° = √3/2"
                    ),
                    formulasBn = listOf(
                        "sin²θ + cos²θ = 1",
                        "1 + tan²θ = sec²θ  |  1 + cot²θ = cosec²θ",
                        "sin30° = 1/2, sin45° = 1/√2, sin60° = √3/2"
                    ),
                    mcqs = listOf(
                        StudyMcq(
                            id = "math_c3_q1",
                            questionEn = "If sinθ = 1/2 (acute), what is the value of cosθ?",
                            questionBn = "sinθ = 1/2 হলে (সূক্ষ্মকোণ), cosθ এর মান কত?",
                            optionsEn = listOf("1/2", "√3/2", "1/√2", "√3"),
                            optionsBn = listOf("1/2", "√3/2", "1/√2", "√3"),
                            correctIndex = 1,
                            explanationEn = "θ = 30°, so cos30° = √3/2.",
                            explanationBn = "θ = 30°, সুতরাং cos30° = √3/2।"
                        )
                    )
                ),
                StudyChapter(
                    id = "math_c4",
                    number = 4,
                    titleEn = "Series, Mensuration & Statistics",
                    titleBn = "সসীম ধারা, পরিমিতি ও পরিসংখ্যান",
                    summaryEn = "Arithmetic/geometric series, area/volume, mean/median/mode, ogive.",
                    summaryBn = "সমান্তর ও গুণোত্তর ধারা, ক্ষেত্রফল-আয়তন, গড়-মধ্যক-প্রচুরক ও অজিভ রেখা।",
                    keyNotesEn = listOf(
                        "In Statistics, check cumulative frequency carefully for median class & ogive curve.",
                        "Remember cylinder, cone, and sphere surface area & volume formulas."
                    ),
                    keyNotesBn = listOf(
                        "পরিসংখ্যানে মধ্যক নির্ণয় ও অজিভ রেখার জন্য ক্রমযোজিত গণসংখ্যা সঠিকভাবে বের করুন।",
                        "আয়তঘনক, সিলিন্ডার ও গোলকের ক্ষেত্রফল ও আয়তনের সূত্রগুলো নিয়মিত ঝালাই করুন।"
                    ),
                    formulasEn = listOf(
                        "AP: T_n = a + (n−1)d  |  S_n = (n/2)[2a + (n−1)d]",
                        "GP: T_n = a·r^(n−1)  |  S_n = a(r^n − 1)/(r − 1)",
                        "Mean = a + (Σf_i·u_i / N) × h"
                    ),
                    formulasBn = listOf(
                        "সমান্তর ধারা: n-তম পদ = a + (n−1)d | সমষ্টি = (n/2)[2a + (n−1)d]",
                        "গুণোত্তর ধারা: n-তম পদ = ar^(n−1)",
                        "সংক্ষিপ্ত পদ্ধতিতে গড় = a + (Σf_i·u_i / N) × h"
                    )
                )
            )
        ),
        StudySubject(
            id = "ict",
            code = "154",
            titleEn = "ICT",
            titleBn = "তথ্য ও যোগাযোগ প্রযুক্তি",
            subtitleEn = "Digital Systems & Productivity",
            subtitleBn = "কম্পিউটার, ইন্টারনেট, ডেটাবেজ ও মাল্টিমিডিয়া",
            category = StudyCategory.COMPULSORY,
            groups = ALL_GROUPS,
            chapters = listOf(
                StudyChapter(
                    id = "ict_c1",
                    number = 1,
                    titleEn = "ICT & Our Bangladesh, Troubleshooting",
                    titleBn = "তথ্য প্রযুক্তি ও কম্পিউটার রক্ষণাবেক্ষণ",
                    summaryEn = "e-Governance, e-Service, antivirus, backup, and safe internet use.",
                    summaryBn = "ই-গভর্ন্যান্স, ই-সার্ভিস, অ্যান্টিভাইরাস, ব্যাকআপ ও নিরাপদ ইন্টারনেট।",
                    keyNotesEn = listOf(
                        "Keep OS updated, use strong passwords, and scan USB drives to avoid malware.",
                        "Differentiate between software updates, disk cleanup, and backup."
                    ),
                    keyNotesBn = listOf(
                        "ম্যালওয়্যার থেকে বাঁচতে অ্যান্টিভাইরাস ব্যবহার, পাসওয়ার্ড সুরক্ষা ও সফটওয়্যার আপডেট জরুরি।",
                        "ই-কমার্স, ই-লার্নিং ও ই-সার্ভিসের বাস্তব উদাহরণ মনে রাখুন।"
                    )
                ),
                StudyChapter(
                    id = "ict_c2",
                    number = 2,
                    titleEn = "Spreadsheets, Multimedia & Database",
                    titleBn = "স্প্রেডশিট, মাল্টিমিডিয়া ও ডেটাবেজ",
                    summaryEn = "Excel formulas, presentation graphics, tables, and SQL basics.",
                    summaryBn = "স্প্রেডশিট সূত্র, গ্রাফিক্স, প্রেজেন্টেশন ও ডেটাবেজের ধারণা।",
                    keyNotesEn = listOf(
                        "Spreadsheet formulas always start with '=' (e.g., =SUM(A1:A5), =AVERAGE(B1:B4)).",
                        "A Database table stores Rows (Records) and Columns (Fields) with a Primary Key."
                    ),
                    keyNotesBn = listOf(
                        "স্প্রেডশিটে প্রতিটি সূত্র '=' চিহ্ন দিয়ে শুরু হয় (যেমন: =SUM(A1:A5))।",
                        "ডেটাবেজ টেবিলে সারি হলো Record এবং কলাম হলো Field।"
                    ),
                    formulasEn = listOf("=SUM(range)", "=AVERAGE(range)", "=MAX(range) / =MIN(range)"),
                    formulasBn = listOf("=SUM(পরিসর)", "=AVERAGE(পরিসর)", "=MAX(পরিসর) / =MIN(পরিসর)"),
                    mcqs = listOf(
                        StudyMcq(
                            id = "ict_c2_q1",
                            questionEn = "Which symbol starts every formula in a spreadsheet?",
                            questionBn = "স্প্রেডশিটে প্রতিটি সূত্র কোন চিহ্ন দিয়ে শুরু হয়?",
                            optionsEn = listOf("+", "#", "=", "@"),
                            optionsBn = listOf("+", "#", "=", "@"),
                            correctIndex = 2,
                            explanationEn = "Spreadsheet formulas always begin with an equals (=) sign.",
                            explanationBn = "স্প্রেডশিটে সূত্র লিখতে শুরুতে '=' চিহ্ন দিতে হয়।"
                        )
                    )
                )
            )
        ),
        StudySubject(
            id = "bgs",
            code = "150",
            titleEn = "Bangladesh & Global Studies",
            titleBn = "বাংলাদেশ ও বিশ্বপরিচয়",
            subtitleEn = "History, Geography, Civics & Economy",
            subtitleBn = "মুক্তিযুদ্ধ, ভূগোল, সংবিধান ও অর্থনীতি",
            category = StudyCategory.COMPULSORY,
            groups = ALL_GROUPS,
            chapters = listOf(
                StudyChapter(
                    id = "bgs_c1",
                    number = 1,
                    titleEn = "Language Movement to Liberation War (1952–1971)",
                    titleBn = "ভাষা আন্দোলন থেকে মুক্তিযুদ্ধ (১৯৫২–১৯৭১)",
                    summaryEn = "Key timeline: 1952, 1954, 1966 Six-Point, 1969, 1970, and 1971.",
                    summaryBn = "১৯৫২ ভাষা আন্দোলন, ১৯৬৬ ছয় দফা, ১৯৬৯ গণঅভ্যুত্থান ও ১৯৭১ মুক্তিযুদ্ধ।",
                    keyNotesEn = listOf(
                        "21 Feb 1952: Language Movement; recognized internationally as Mother Language Day.",
                        "7 Mar 1971: Historic speech by Bangabandhu; 16 Dec 1971: Victory Day."
                    ),
                    keyNotesBn = listOf(
                        "১৯৫২ সালের ২১শে ফেব্রুয়ারি ভাষা আন্দোলন ও আন্তর্জাতিক মাতৃভাষা দিবস।",
                        "১৯৬৬ সালের ছয় দফা বাঙালির মুক্তির সনদ; ১৯৭১ সালের ১৬ ডিসেম্বর বিজয় দিবস।"
                    )
                ),
                StudyChapter(
                    id = "bgs_c2",
                    number = 2,
                    titleEn = "Rivers, Climate & Economy of Bangladesh",
                    titleBn = "নদ-নদী, জলবায়ু ও বাংলাদেশের অর্থনীতি",
                    summaryEn = "Padma-Meghna-Jamuna system, monsoon climate, GDP, and SDGs.",
                    summaryBn = "পদ্মা-মেঘনা-যমুনা নদী ব্যবস্থা, মৌসুমি জলবায়ু ও জাতীয় অর্থনীতি।",
                    keyNotesEn = listOf(
                        "Bangladesh has a tropical monsoon climate with 3 main seasons.",
                        "Main economic sectors: Agriculture, Industry (RMG), and Services."
                    ),
                    keyNotesBn = listOf(
                        "বাংলাদেশ ক্রান্তীয় মৌসুমি জলবায়ুর দেশ; প্রধান তিনটি ঋতু গ্রীষ্ম, বর্ষা ও শীত।",
                        "অর্থনীতির প্রধান খাত: কৃষি, শিল্প (পোশাক শিল্প) ও সেবা খাত।"
                    )
                )
            )
        ),
        StudySubject(
            id = "rel",
            code = "111",
            titleEn = "Religion & Moral Education",
            titleBn = "ধর্ম ও নৈতিক শিক্ষা",
            subtitleEn = "Values, Worship & Social Harmony",
            subtitleBn = "নৈতিক মূল্যবোধ, ইবাদত ও সামাজিক সম্প্রীতি",
            category = StudyCategory.COMPULSORY,
            groups = ALL_GROUPS,
            chapters = listOf(
                StudyChapter(
                    id = "rel_c1",
                    number = 1,
                    titleEn = "Core Beliefs, Ethics & Human Rights",
                    titleBn = "মৌলিক বিশ্বাস, নৈতিকতা ও মানবাধিকার",
                    summaryEn = "Truthfulness, honesty, patience, respect for parents, and kindness.",
                    summaryBn = "সত্যবাদিতা, সততা, ধৈর্য, পিতা-মাতার প্রতি শ্রদ্ধা ও মানবসেবা।",
                    keyNotesEn = listOf(
                        "Focus on your chosen stream (Islam, Hindu, Buddhist, or Christian) textbook.",
                        "Link moral principles to real-life student integrity and community harmony."
                    ),
                    keyNotesBn = listOf(
                        "নিজ নিজ ধর্ম (ইসলাম, হিন্দু, বৌদ্ধ বা খ্রিষ্টধর্ম) পাঠ্যবইয়ের মূল অধ্যায়গুলো অনুসরণ করুন।",
                        "সৃজনশীল প্রশ্নে নৈতিক শিক্ষা ও বাস্তব জীবনের উদাহরণ সংযুক্ত করুন।"
                    )
                ),
                StudyChapter(
                    id = "rel_c2",
                    number = 2,
                    titleEn = "Ideal Character & Social Responsibility",
                    titleBn = "আদর্শ জীবনচরিত ও সামাজিক দায়িত্ব",
                    summaryEn = "Charity, helping neighbors, environmental care, and avoiding harm.",
                    summaryBn = "পরোপকার, প্রতিবেশীর হক, পরিবেশ রক্ষা ও অসৎ কাজ বর্জন।",
                    keyNotesEn = listOf(
                        "Summarize key historical examples and teachings for short & creative answers.",
                        "Respect across all faiths builds peaceful society and citizenship."
                    ),
                    keyNotesBn = listOf(
                        "ধর্মীয় ও নৈতিক শিক্ষার আলোকে সহমর্মিতা, ক্ষমা ও সাম্প্রদায়িক সম্প্রীতির গুরুত্ব লিখুন।"
                    )
                )
            )
        )
    )
}
