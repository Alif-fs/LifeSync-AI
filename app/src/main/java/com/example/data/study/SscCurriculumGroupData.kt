package com.example.data.study

/**
 * Group-specific subjects for Bangladesh NCTB Class 9–10 (SSC 2027):
 * Science, Business Studies, and Humanities.
 */
internal object SscCurriculumGroupData {

    val subjects: List<StudySubject> = listOf(
        // ───────── SCIENCE GROUP ─────────
        StudySubject(
            id = "phy",
            code = "136",
            titleEn = "Physics",
            titleBn = "পদার্থবিজ্ঞান",
            subtitleEn = "Motion, Force, Energy, Waves & Electricity",
            subtitleBn = "গতি, বল, কাজ-শক্তি, আলো ও তড়িৎ",
            category = StudyCategory.GROUP,
            groups = setOf(StudyGroup.SCIENCE),
            chapters = listOf(
                StudyChapter(
                    id = "phy_c1",
                    number = 1,
                    titleEn = "Motion & Force (Ch 2–3)",
                    titleBn = "গতি ও বল (অধ্যায় ২–৩)",
                    summaryEn = "Equations of motion, Newton's laws, momentum, and friction.",
                    summaryBn = "গতির সমীকরণ, নিউটনের সূত্র, ভরবেগ ও ঘর্ষণ।",
                    keyNotesEn = listOf(
                        "Vector has magnitude + direction (velocity, force); Scalar has only magnitude (speed, mass).",
                        "Momentum conservation: total momentum before collision = total momentum after.",
                        "Friction always opposes relative motion."
                    ),
                    keyNotesBn = listOf(
                        "ভেক্টর রাশির মান ও দিক উভয়ই আছে; স্কেলার রাশির কেবল মান আছে।",
                        "সংঘর্ষের আগে ও পরে মোট ভরবেগ সর্বদা সংরক্ষিত থাকে।",
                        "ঘর্ষণ বল সর্বদা গতির বিপরীত দিকে ক্রিয়া করে।"
                    ),
                    formulasEn = listOf(
                        "v = u + at  |  s = ut + ½at²  |  v² = u² + 2as",
                        "F = ma  |  p = mv  |  m₁u₁ + m₂u₂ = m₁v₁ + m₂v₂"
                    ),
                    formulasBn = listOf(
                        "v = u + at  |  s = ut + ½at²  |  v² = u² + 2as",
                        "F = ma  |  p = mv  |  m₁u₁ + m₂u₂ = m₁v₁ + m₂v₂"
                    ),
                    mcqs = listOf(
                        StudyMcq(
                            id = "phy_c1_q1",
                            questionEn = "What is the SI unit of force?",
                            questionBn = "বলের এসআই (SI) একক কী?",
                            optionsEn = listOf("Joule", "Watt", "Newton", "Pascal"),
                            optionsBn = listOf("জুল", "ওয়াট", "নিউটন", "প্যাসকেল"),
                            correctIndex = 2,
                            explanationEn = "1 Newton (N) = 1 kg·m/s².",
                            explanationBn = "১ নিউটন (N) = ১ kg·m/s²।"
                        )
                    )
                ),
                StudyChapter(
                    id = "phy_c2",
                    number = 2,
                    titleEn = "Work, Power & Energy (Ch 4)",
                    titleBn = "কাজ, ক্ষমতা ও শক্তি (অধ্যায় ৪)",
                    summaryEn = "Kinetic/potential energy, efficiency, and conservation of energy.",
                    summaryBn = "গতিশক্তি, বিভবশক্তি, কর্মদক্ষতা ও শক্তির সংরক্ষণশীলতা।",
                    keyNotesEn = listOf(
                        "Kinetic energy depends on square of velocity (doubling speed quadruples KE).",
                        "Efficiency (%) = (Effective Output Energy / Total Input Energy) × 100."
                    ),
                    keyNotesBn = listOf(
                        "বেগ দ্বিগুণ করলে গতিশক্তি চারগুণ হয় (E_k = ½mv²)।",
                        "কর্মদক্ষতা (η) = (লভ্য কার্যকর শক্তি / মোট প্রদত্ত শক্তি) × ১০০%।"
                    ),
                    formulasEn = listOf(
                        "W = Fs  |  P = W/t  |  E_k = ½mv²  |  E_p = mgh",
                        "η = (P_out / P_in) × 100%"
                    ),
                    formulasBn = listOf(
                        "W = Fs  |  P = W/t  |  E_k = ½mv²  |  E_p = mgh",
                        "η = (P_out / P_in) × 100%"
                    )
                ),
                StudyChapter(
                    id = "phy_c3",
                    number = 3,
                    titleEn = "Waves, Light & Current Electricity (Ch 7–11)",
                    titleBn = "তরঙ্গ, আলো ও চল তড়িৎ (অধ্যায় ৭–১১)",
                    summaryEn = "Mirrors/lenses, Ohm's law, series/parallel circuits, and power.",
                    summaryBn = "দর্পণ-লেন্স, ওহমের সূত্র, শ্রেণি ও সমান্তরাল বর্তনী।",
                    keyNotesEn = listOf(
                        "Echo requires at least 16.6 m distance in air at 0°C (≈17.2 m at 20°C).",
                        "Series: current same; Parallel: voltage same across branches."
                    ),
                    keyNotesBn = listOf(
                        "শব্দের প্রতিধ্বনি শুনতে হলে প্রতিফলক ও উৎসের ন্যূনতম দূরত্ব প্রায় ১৬.৬ মিটার (০° সে.)।",
                        "শ্রেণি বর্তনীতে তড়িৎ প্রবাহ সমান; সমান্তরাল বর্তনীতে বিভব পার্থক্য সমান।"
                    ),
                    formulasEn = listOf(
                        "v = fλ  |  1/u + 1/v = 1/f  |  P_lens = 1/f(m)",
                        "V = IR  |  R_s = R₁ + R₂  |  1/R_p = 1/R₁ + 1/R₂  |  P = VI"
                    ),
                    formulasBn = listOf(
                        "v = fλ  |  1/u + 1/v = 1/f  |  P_lens = 1/f(m)",
                        "V = IR  |  R_s = R₁ + R₂  |  1/R_p = 1/R₁ + 1/R₂  |  P = VI"
                    )
                )
            )
        ),
        StudySubject(
            id = "chem",
            code = "137",
            titleEn = "Chemistry",
            titleBn = "রসায়ন",
            subtitleEn = "Atoms, Periodic Table, Bonding & Moles",
            subtitleBn = "পরমাণুর গঠন, পর্যায় সারণি, বন্ধন ও মোল ধারণা",
            category = StudyCategory.GROUP,
            groups = setOf(StudyGroup.SCIENCE),
            chapters = listOf(
                StudyChapter(
                    id = "chem_c1",
                    number = 1,
                    titleEn = "Structure of Matter & Periodic Table (Ch 3–4)",
                    titleBn = "পদার্থের গঠন ও পর্যায় সারণি (অধ্যায় ৩–৪)",
                    summaryEn = "Electron configuration, isotopes, periods, groups, and periodic trends.",
                    summaryBn = "ইলেকট্রন বিন্যাস, আইসোটোপ, পর্যায় ও গ্রুপের ধর্ম।",
                    keyNotesEn = listOf(
                        "Atomic number = number of protons; Mass number = protons + neutrons.",
                        "Across a period (left→right): atomic radius decreases, electronegativity increases."
                    ),
                    keyNotesBn = listOf(
                        "পারমাণবিক সংখ্যা = প্রোটন সংখ্যা; ভর সংখ্যা = প্রোটন + নিউট্রন সংখ্যা।",
                        "একই পর্যায়ে বাম থেকে ডানে গেলে পরমাণুর আকার কমে।"
                    ),
                    formulasEn = listOf("Max electrons in shell n = 2n²"),
                    formulasBn = listOf("n-তম শক্তিস্তরে সর্বোচ্চ ইলেকট্রন = 2n²")
                ),
                StudyChapter(
                    id = "chem_c2",
                    number = 2,
                    titleEn = "Chemical Bonding & Mole Concept (Ch 5–6)",
                    titleBn = "রাসায়নিক বন্ধন ও মোলের ধারণা (অধ্যায় ৫–৬)",
                    summaryEn = "Ionic vs covalent bonds, Avogadro's number, and molarity.",
                    summaryBn = "আয়নিক ও সমযোজী বন্ধন, অ্যাভোগাড্রো সংখ্যা ও মোলারিটি।",
                    keyNotesEn = listOf(
                        "Ionic bond = electron transfer (metal + non-metal); Covalent = electron sharing.",
                        "1 mole = 6.023 × 10²³ particles = 22.4 L gas at STP."
                    ),
                    keyNotesBn = listOf(
                        "আয়নিক বন্ধন: ইলেকট্রন আদান-প্রদান (ধাতু + অধাতু); সমযোজী: ইলেকট্রন শেয়ার।",
                        "১ মোল = ৬.০২৩ × ১০²³ টি কণা = প্রমাণ অবস্থায় (STP) ২২.৪ লিটার গ্যাস।"
                    ),
                    formulasEn = listOf(
                        "n = w / M = V(L) / 22.4 (STP)",
                        "Molarity: S = (1000 × w) / (M × V_mL)"
                    ),
                    formulasBn = listOf(
                        "n = w / M = V(L) / 22.4 (STP)",
                        "মোলারিটি: S = (1000 × w) / (M × V_mL)"
                    ),
                    mcqs = listOf(
                        StudyMcq(
                            id = "chem_c2_q1",
                            questionEn = "What is the molar volume of any gas at STP?",
                            questionBn = "প্রমাণ অবস্থায় (STP) ১ মোল যেকোনো গ্যাসের আয়তন কত?",
                            optionsEn = listOf("11.2 L", "22.4 L", "24.0 L", "44.8 L"),
                            optionsBn = listOf("১১.২ লি.", "২২.৪ লি.", "২৪.০ লি.", "৪৪.৮ লি."),
                            correctIndex = 1,
                            explanationEn = "At STP (0°C, 1 atm), 1 mole of ideal gas occupies 22.4 L.",
                            explanationBn = "STP-তে (০° সে. ও ১ atm) ১ মোল গ্যাসের আয়তন ২২.৪ লিটার।"
                        )
                    )
                )
            )
        ),
        StudySubject(
            id = "bio",
            code = "138",
            titleEn = "Biology",
            titleBn = "জীববিজ্ঞান",
            subtitleEn = "Cells, Photosynthesis, Circulation & Genetics",
            subtitleBn = "কোষ, সালোকসংশ্লেষণ, রক্তসংবহন ও বংশগতি",
            category = StudyCategory.GROUP,
            groups = setOf(StudyGroup.SCIENCE),
            chapters = listOf(
                StudyChapter(
                    id = "bio_c1",
                    number = 1,
                    titleEn = "Cell, Tissue & Bioenergetics (Ch 2–4)",
                    titleBn = "জীবকোষ, টিস্যু ও জীবনীশক্তি (অধ্যায় ২–৪)",
                    summaryEn = "Organelles, plant vs animal cells, photosynthesis, and respiration.",
                    summaryBn = "কোষীয় অঙ্গাণু, উদ্ভিদ ও প্রাণী কোষ, সালোকসংশ্লেষণ ও শ্বসন।",
                    keyNotesEn = listOf(
                        "Mitochondria = powerhouse (ATP production); Chloroplast = site of photosynthesis.",
                        "Light phase occurs in grana; dark phase (Calvin cycle) in stroma."
                    ),
                    keyNotesBn = listOf(
                        "মাইটোকন্ড্রিয়াকে কোষের শক্তিঘর বলা হয়; ক্লোরোপ্লাস্টে সালোকসংশ্লেষণ হয়।",
                        "আলোক পর্যায় গ্রানায় এবং অন্ধকার পর্যায় স্ট্রোমায় ঘটে।"
                    ),
                    formulasEn = listOf("6CO₂ + 12H₂O → C₆H₁₂O₆ + 6O₂ + 6H₂O (sunlight, chlorophyll)"),
                    formulasBn = listOf("6CO₂ + 12H₂O → C₆H₁₂O₆ + 6O₂ + 6H₂O (সূর্যালোক ও ক্লোরোফিল)")
                ),
                StudyChapter(
                    id = "bio_c2",
                    number = 2,
                    titleEn = "Transport, Excretion & Heredity (Ch 6–12)",
                    titleBn = "পরিবহন, রেচন ও বংশগতি (অধ্যায় ৬–১২)",
                    summaryEn = "Human heart chambers, nephron filtration, DNA/RNA, and chromosomes.",
                    summaryBn = "হৃৎপিণ্ডের প্রকোষ্ঠ, নেফ্রন, ডিএনএ ও বংশগতির সূত্র।",
                    keyNotesEn = listOf(
                        "Human heart has 4 chambers: 2 atria and 2 ventricles.",
                        "Humans have 46 chromosomes (23 pairs): 22 pairs autosomes + 1 pair sex chromosomes."
                    ),
                    keyNotesBn = listOf(
                        "মানব হৃৎপিণ্ড চার প্রকোষ্ঠবিশিষ্ট (২টি অলিন্দ ও ২টি নিলয়)।",
                        "মানবদেহে ৪৬টি (২৩ জোড়া) ক্রোমোজোম থাকে।"
                    )
                )
            )
        ),
        StudySubject(
            id = "hmath",
            code = "126",
            titleEn = "Higher Mathematics",
            titleBn = "উচ্চতর গণিত",
            subtitleEn = "Vectors, Coord Geometry, Calculus Basics & Prob",
            subtitleBn = "স্থানাঙ্ক জ্যামিতি, ভেক্টর, দ্বিপদী ও সম্ভাবনা",
            category = StudyCategory.GROUP,
            groups = setOf(StudyGroup.SCIENCE),
            chapters = listOf(
                StudyChapter(
                    id = "hmath_c1",
                    number = 1,
                    titleEn = "Coordinate Geometry & Straight Lines (Ch 11)",
                    titleBn = "স্থানাঙ্ক জ্যামিতি ও সরলরেখা (অধ্যায় ১১)",
                    summaryEn = "Distance formula, slope, area of triangle, and line equation.",
                    summaryBn = "দুই বিন্দুর দূরত্ব, ঢাল, ত্রিভুজের ক্ষেত্রফল ও সরলরেখার সমীকরণ।",
                    keyNotesEn = listOf(
                        "Parallel lines have equal slopes (m₁ = m₂).",
                        "Perpendicular lines satisfy m₁ · m₂ = −1."
                    ),
                    keyNotesBn = listOf(
                        "সমান্তরাল রেখার ঢাল সমান (m₁ = m₂)।",
                        "লম্ব রেখাদ্বয়ের ঢালের গুণফল −1 (m₁ · m₂ = −1)।"
                    ),
                    formulasEn = listOf(
                        "d = √[(x₂−x₁)² + (y₂−y₁)²]",
                        "m = (y₂−y₁)/(x₂−x₁)  |  y − y₁ = m(x − x₁)"
                    ),
                    formulasBn = listOf(
                        "d = √[(x₂−x₁)² + (y₂−y₁)²]",
                        "m = (y₂−y₁)/(x₂−x₁)  |  y − y₁ = m(x − x₁)"
                    )
                ),
                StudyChapter(
                    id = "hmath_c2",
                    number = 2,
                    titleEn = "Probability & Binomial Expansion (Ch 10, 14)",
                    titleBn = "সম্ভাবনা ও দ্বিপদী বিস্তৃতি (অধ্যায় ১০, ১৪)",
                    summaryEn = "Sample space, favorable outcomes, Pascal's triangle, and nCr.",
                    summaryBn = "নমুনা ক্ষেত্র, সম্ভাবনার সূত্র ও প্যাসকেলের ত্রিভুজ।",
                    keyNotesEn = listOf(
                        "Probability is always between 0 (impossible) and 1 (certain).",
                        "Sum of probability of an event and its complement is 1."
                    ),
                    keyNotesBn = listOf(
                        "যেকোনো ঘটনার সম্ভাবনা ০ থেকে ১-এর মধ্যে থাকে।",
                        "P(A) + P(A') = 1।"
                    ),
                    formulasEn = listOf(
                        "P(E) = Favorable Outcomes / Total Outcomes",
                        "(1 + y)^n = 1 + nC₁·y + nC₂·y² + ... + y^n"
                    ),
                    formulasBn = listOf(
                        "P(E) = অনুকূল ফলাফল / মোট সম্ভাব্য ফলাফল",
                        "(1 + y)^n = 1 + nC₁·y + nC₂·y² + ... + y^n"
                    )
                )
            )
        ),

        // ───────── BUSINESS STUDIES GROUP ─────────
        StudySubject(
            id = "acc",
            code = "146",
            titleEn = "Accounting",
            titleBn = "হিসাববিজ্ঞান",
            subtitleEn = "Accounting Equation, Ledger & Trial Balance",
            subtitleBn = "হিসাব সমীকরণ, জাবেদা, খতিয়ান ও রেওয়ামিল",
            category = StudyCategory.GROUP,
            groups = setOf(StudyGroup.BUSINESS),
            chapters = listOf(
                StudyChapter(
                    id = "acc_c1",
                    number = 1,
                    titleEn = "Transactions & Accounting Equation (Ch 2)",
                    titleBn = "লেনদেন ও হিসাব সমীকরণ (অধ্যায় ২)",
                    summaryEn = "Double-entry system, A = L + E, and golden rules of Debit/Credit.",
                    summaryBn = "দু-তরফা দাখিলা পদ্ধতি, A = L + E ও ডেবিট-ক্রেডিট নিয়ম।",
                    keyNotesEn = listOf(
                        "Every financial event affects at least two accounts equally.",
                        "Asset & Expense increase → Debit; Liability, Income & Capital increase → Credit."
                    ),
                    keyNotesBn = listOf(
                        "প্রতিটি লেনদেনের দুটি পক্ষ থাকে (ডেবিট ও ক্রেডিট সমান)।",
                        "সম্পদ ও ব্যয় বাড়লে ডেবিট; দায়, আয় ও মূলধন বাড়লে ক্রেডিট।"
                    ),
                    formulasEn = listOf("A = L + E  (Assets = Liabilities + Owner's Equity)"),
                    formulasBn = listOf("A = L + E  (সম্পদ = দায় + মালিকানাস্বত্ব)"),
                    mcqs = listOf(
                        StudyMcq(
                            id = "acc_c1_q1",
                            questionEn = "If Assets = ৳50,000 and Liabilities = ৳18,000, Owner's Equity is:",
                            questionBn = "সম্পদ ৫০,০০০ টাকা এবং দায় ১৮,০০০ টাকা হলে মালিকানাস্বত্ব কত?",
                            optionsEn = listOf("৳68,000", "৳32,000", "৳28,000", "৳18,000"),
                            optionsBn = listOf("৬৮,০০০ টাকা", "৩২,০০০ টাকা", "২৮,০০০ টাকা", "১৮,০০০ টাকা"),
                            correctIndex = 1,
                            explanationEn = "E = A − L = 50,000 − 18,000 = ৳32,000.",
                            explanationBn = "E = A − L = ৫০,০০০ − ১৮,০০০ = ৩২,০০০ টাকা।"
                        )
                    )
                ),
                StudyChapter(
                    id = "acc_c2",
                    number = 2,
                    titleEn = "Journal, Ledger, Cash Book & Financial Statements",
                    titleBn = "জাবেদা, খতিয়ান, নগদান বই ও আর্থিক বিবরণী",
                    summaryEn = "Trial balance checks, gross profit, and balance sheet structure.",
                    summaryBn = "রেওয়ামিল, মোট মুনাফা, নিট মুনাফা ও আর্থিক অবস্থার বিবরণী।",
                    keyNotesEn = listOf(
                        "Opening Cash, Closing Stock, and Bank Balance rules are top exam items.",
                        "Gross Profit = Net Sales − Cost of Goods Sold."
                    ),
                    keyNotesBn = listOf(
                        "মোট মুনাফা = নিট বিক্রয় − বিক্রীত পণ্যের ব্যয়।",
                        "আর্থিক অবস্থার বিবরণীতে মোট সম্পদ = মোট দায় ও মালিকানাস্বত্ব।"
                    ),
                    formulasEn = listOf("COGS = Opening Stock + Net Purchases + Direct Expenses − Closing Stock"),
                    formulasBn = listOf("বিক্রীত পণ্যের ব্যয় = প্রারম্ভিক মজুদ + নিট ক্রয় + প্রত্যক্ষ খরচ − সমাপনী মজুদ")
                )
            )
        ),
        StudySubject(
            id = "fin",
            code = "152",
            titleEn = "Finance & Banking",
            titleBn = "ফিন্যান্স ও ব্যাংকিং",
            subtitleEn = "Time Value of Money, Risk & Banking",
            subtitleBn = "অর্থের সময়মূল্য, ঝুঁকি ও ব্যাংকিং ব্যবস্থা",
            category = StudyCategory.GROUP,
            groups = setOf(StudyGroup.BUSINESS),
            chapters = listOf(
                StudyChapter(
                    id = "fin_c1",
                    number = 1,
                    titleEn = "Time Value of Money & Risk (Ch 3–4)",
                    titleBn = "অর্থের সময়মূল্য ও ঝুঁকি-অনিশ্চয়তা (অধ্যায় ৩–৪)",
                    summaryEn = "Compounding, discounting, future/present value, and Rule of 72.",
                    summaryBn = "চক্রবৃদ্ধি, বাট্টাকরণ, বর্তমান ও ভবিষ্যৎ মূল্য।",
                    keyNotesEn = listOf(
                        "Money today is worth more than the same amount in the future due to earning power.",
                        "Higher return usually comes with higher risk."
                    ),
                    keyNotesBn = listOf(
                        "সুদের হারের কারণে আজকের অর্থের মূল্য ভবিষ্যতের সমপরিমাণ অর্থের চেয়ে বেশি।",
                        "ঝুঁকি যত বেশি, প্রত্যাশিত আয়ের হার সাধারণত তত বেশি।"
                    ),
                    formulasEn = listOf(
                        "FV = PV × (1 + i)^n  |  PV = FV / (1 + i)^n",
                        "Compounding m times/yr: FV = PV × (1 + i/m)^(n×m)"
                    ),
                    formulasBn = listOf(
                        "FV = PV × (1 + i)^n  |  PV = FV / (1 + i)^n",
                        "বছরে m বার চক্রবৃদ্ধি: FV = PV × (1 + i/m)^(n×m)"
                    )
                )
            )
        ),
        StudySubject(
            id = "bus",
            code = "143",
            titleEn = "Business Entrepreneurship",
            titleBn = "ব্যবসায় উদ্যোগ",
            subtitleEn = "Enterprise, Ownership & Ethics",
            subtitleBn = "উদ্যোগ, মালিকানার ধরন ও ব্যবসায়িক নৈতিকতা",
            category = StudyCategory.GROUP,
            groups = setOf(StudyGroup.BUSINESS),
            chapters = listOf(
                StudyChapter(
                    id = "bus_c1",
                    number = 1,
                    titleEn = "Forms of Business & Entrepreneurship",
                    titleBn = "ব্যবসায়ের ধরন ও উদ্যোগের গুণাবলি",
                    summaryEn = "Sole proprietorship, partnership, company, and cooperative societies.",
                    summaryBn = "একমালিকানা, অংশীদারি, যৌথমূলধনী ও সমবায় সমিতি।",
                    keyNotesEn = listOf(
                        "Sole proprietorship is easiest to start; Joint-stock company has limited liability.",
                        "A partnership deed prevents future profit-sharing disputes."
                    ),
                    keyNotesBn = listOf(
                        "একমালিকানা ব্যবসায় গঠন সবচেয়ে সহজ; যৌথমূলধনী কোম্পানিতে দায় সীমিত।",
                        "অংশীদারি ব্যবসায় লিখিত চুক্তিপত্র ভবিষ্যৎ বিরোধ কমায়।"
                    )
                )
            )
        ),

        // ───────── HUMANITIES GROUP ─────────
        StudySubject(
            id = "hist",
            code = "153",
            titleEn = "History & World Civilization",
            titleBn = "ইতিহাস ও বিশ্বসভ্যতা",
            subtitleEn = "Ancient Civilizations & Bengal History",
            subtitleBn = "প্রাচীন সভ্যতা ও বাংলার ইতিহাস",
            category = StudyCategory.GROUP,
            groups = setOf(StudyGroup.HUMANITIES),
            chapters = listOf(
                StudyChapter(
                    id = "hist_c1",
                    number = 1,
                    titleEn = "Ancient Civilizations & Bengal Dynasties",
                    titleBn = "প্রাচীন সভ্যতা ও বাংলার রাজবংশ",
                    summaryEn = "Egypt, Indus, Mesopotamia, Pala & Sena eras in Bengal.",
                    summaryBn = "মিশরীয়, সিন্ধু ও মেসোপটেমীয় সভ্যতা এবং পাল-সেন যুগ।",
                    keyNotesEn = listOf(
                        "Indus Valley Civilization is known for planned drainage & grid roads.",
                        "Pala dynasty promoted Buddhist learning centers like Somapura Mahavihara."
                    ),
                    keyNotesBn = listOf(
                        "সিন্ধু সভ্যতা উন্নত নগর পরিকল্পনা ও পয়ঃনিষ্কাশন ব্যবস্থার জন্য বিখ্যাত।",
                        "পাল যুগে পাহাড়পুরের সোমপুর মহাবিহারের মতো শিক্ষাকেন্দ্র গড়ে উঠেছিল।"
                    )
                )
            )
        ),
        StudySubject(
            id = "geo",
            code = "110",
            titleEn = "Geography & Environment",
            titleBn = "ভূগোল ও পরিবেশ",
            subtitleEn = "Earth, Atmosphere & Bangladesh Maps",
            subtitleBn = "পৃথিবী, বায়ুমণ্ডল ও বাংলাদেশের মানচিত্র",
            category = StudyCategory.GROUP,
            groups = setOf(StudyGroup.HUMANITIES),
            chapters = listOf(
                StudyChapter(
                    id = "geo_c1",
                    number = 1,
                    titleEn = "Solar System, Atmosphere & Climate Change",
                    titleBn = "সৌরজগৎ, বায়ুমণ্ডল ও জলবায়ু পরিবর্তন",
                    summaryEn = "Layers of atmosphere, latitude/longitude, earthquakes, and cyclones.",
                    summaryBn = "বায়ুমণ্ডলের স্তর, অক্ষরেখা-দ্রাঘিমা, ভূমিকম্প ও ঘূর্ণিঝড়।",
                    keyNotesEn = listOf(
                        "1° longitude difference equals 4 minutes of local time.",
                        "Weather happens in the troposphere; ozone layer lies in the stratosphere."
                    ),
                    keyNotesBn = listOf(
                        "১° দ্রাঘিমার পার্থক্যে সময়ের পার্থক্য ৪ মিনিট।",
                        "ঝড়-বৃষ্টি ট্রপোমণ্ডলে এবং ওজোন স্তর স্ট্র্যাটোমণ্ডলে থাকে।"
                    ),
                    formulasEn = listOf("Time difference: 1° longitude = 4 minutes"),
                    formulasBn = listOf("সময়ের পার্থক্য: ১° দ্রাঘিমা = ৪ মিনিট")
                )
            )
        ),
        StudySubject(
            id = "econ",
            code = "141",
            titleEn = "Economics",
            titleBn = "অর্থনীতি",
            subtitleEn = "Demand, Supply, Market & National Income",
            subtitleBn = "চাহিদা, জোগান, বাজার ও জাতীয় আয়",
            category = StudyCategory.GROUP,
            groups = setOf(StudyGroup.HUMANITIES),
            chapters = listOf(
                StudyChapter(
                    id = "econ_c1",
                    number = 1,
                    titleEn = "Demand, Supply & Equilibrium (Ch 3)",
                    titleBn = "চাহিদা, জোগান ও ভারসাম্য দাম (অধ্যায় ৩)",
                    summaryEn = "Law of demand, supply curve, and GDP vs GNP basics.",
                    summaryBn = "চাহিদা বিধি, জোগান বিধি ও জিডিপি বনাম জিএনপি।",
                    keyNotesEn = listOf(
                        "Law of Demand: price rises → quantity demanded falls (other things equal).",
                        "Market equilibrium occurs where Quantity Demanded = Quantity Supplied."
                    ),
                    keyNotesBn = listOf(
                        "চাহিদা বিধি: দাম বাড়লে চাহিদার পরিমাণ কমে (অন্যান্য অবস্থা স্থির থাকলে)।",
                        "ভারসাম্য দাম নির্ধারিত হয় যেখানে চাহিদা = জোগান।"
                    ),
                    formulasEn = listOf("Equilibrium: Q_d = Q_s", "GDP = C + I + G + (X − M)"),
                    formulasBn = listOf("ভারসাম্য: Q_d = Q_s", "GDP = C + I + G + (X − M)")
                )
            )
        ),
        StudySubject(
            id = "civ",
            code = "140",
            titleEn = "Civics & Citizenship",
            titleBn = "পৌরনীতি ও নাগরিকতা",
            subtitleEn = "State, Constitution & Democracy",
            subtitleBn = "রাষ্ট্র, সংবিধান ও গণতন্ত্র",
            category = StudyCategory.GROUP,
            groups = setOf(StudyGroup.HUMANITIES),
            chapters = listOf(
                StudyChapter(
                    id = "civ_c1",
                    number = 1,
                    titleEn = "State Elements, Rights & Constitution",
                    titleBn = "রাষ্ট্রের উপাদান, অধিকার ও সংবিধান",
                    summaryEn = "Four elements of a state, fundamental rights, and local government.",
                    summaryBn = "রাষ্ট্রের ৪টি উপাদান, মৌলিক অধিকার ও স্থানীয় সরকার।",
                    keyNotesEn = listOf(
                        "A state requires 4 elements: Population, Territory, Government, Sovereignty.",
                        "Local government in Bangladesh: Union Parishad, Upazila, Zila, Municipality, City Corp."
                    ),
                    keyNotesBn = listOf(
                        "রাষ্ট্রের ৪টি উপাদান: জনসমষ্টি, নির্দিষ্ট ভূখণ্ড, সরকার ও সার্বভৌমত্ব।",
                        "গণতন্ত্রে নাগরিকের মৌলিক অধিকার ও দায়িত্ব পরস্পর সম্পর্কযুক্ত।"
                    )
                )
            )
        ),

        // ───────── GENERAL SCIENCE (BUSINESS & HUMANITIES) ─────────
        StudySubject(
            id = "gsci",
            code = "127",
            titleEn = "General Science",
            titleBn = "সাধারণ বিজ্ঞান",
            subtitleEn = "Nutrition, Health, Light & Environment",
            subtitleBn = "পুষ্টি, স্বাস্থ্য, আলো ও পরিবেশ",
            category = StudyCategory.GROUP,
            groups = setOf(StudyGroup.BUSINESS, StudyGroup.HUMANITIES),
            chapters = listOf(
                StudyChapter(
                    id = "gsci_c1",
                    number = 1,
                    titleEn = "Food, Nutrition & Everyday Chemistry",
                    titleBn = "খাদ্য, পুষ্টি ও প্রাত্যহিক জীবনের বিজ্ঞান",
                    summaryEn = "Balanced diet, BMI, vitamins, acids/bases, and water purification.",
                    summaryBn = "সুষম খাদ্য, বিএমআই, ভিটামিন, এসিড-ক্ষার ও পানি বিশুদ্ধকরণ।",
                    keyNotesEn = listOf(
                        "Balanced diet includes carbs, protein, fat, vitamins, minerals, and water.",
                        "pH < 7 is acidic, pH = 7 is neutral, pH > 7 is basic/alkaline."
                    ),
                    keyNotesBn = listOf(
                        "সুষম খাদ্যে শর্করা, আমিষ, স্নেহ, ভিটামিন, খনিজ ও পানি সঠিক অনুপাতে থাকে।",
                        "pH ৭-এর কম হলে অম্লীয়, ৭ হলে নিরপেক্ষ এবং ৭-এর বেশি হলে ক্ষারীয়।"
                    ),
                    formulasEn = listOf("BMI = Weight (kg) / Height² (m²)"),
                    formulasBn = listOf("BMI = ওজন (কেজি) / উচ্চতা² (মিটার²)")
                )
            )
        )
    )
}
