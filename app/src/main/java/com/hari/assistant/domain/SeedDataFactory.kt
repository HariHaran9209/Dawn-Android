package com.hari.assistant.domain

import com.hari.assistant.model.ActiveTimerState
import com.hari.assistant.model.ClassPeriod
import com.hari.assistant.model.CollegeLeaveCycleRule
import com.hari.assistant.model.DailyHabit
import com.hari.assistant.model.DayOrderConfig
import com.hari.assistant.model.ExamPauseMode
import com.hari.assistant.model.FollowUpAppData
import com.hari.assistant.model.FoodHealthTag
import com.hari.assistant.model.FoodItem
import com.hari.assistant.model.LocationTimeWindows
import com.hari.assistant.model.LocationZonePoint
import com.hari.assistant.model.RoutineBlock
import com.hari.assistant.model.SubjectInfo
import com.hari.assistant.model.SubjectSyllabus
import com.hari.assistant.model.SyllabusTopic
import com.hari.assistant.model.SyllabusUnit
import com.hari.assistant.model.TaskLocation
import com.hari.assistant.model.TimeCategory
import com.hari.assistant.model.WorkoutExercise
import java.time.LocalDate

object SeedDataFactory {

    private fun topic(id: String, title: String): SyllabusTopic =
        SyllabusTopic(
            id = id,
            title = title,
            isCompleted = false,
            isCollegeCompleted = false,
            isPersonalCompleted = false,
            examTag = "",
            estimatedMinutes = 45,
        )

    fun createPaavaiSubjects(): List<SubjectInfo> = listOf(
        SubjectInfo(
            id = "tamil",
            code = "GE23101",
            name = "தமிழர்மரபு / Heritage of Tamils",
            shortName = "TAMIL",
            faculty = "Mrs. P. Pushpa",
            defaultRoom = "",
            credits = 1,
            colorHex = 0xFFFFB86C,
        ),
        SubjectInfo(
            id = "mc",
            code = "MA23101",
            name = "Matrices & Calculus",
            shortName = "M&C",
            faculty = "Ms. K. Rajeswari",
            defaultRoom = "",
            credits = 4,
            colorHex = 0xFFFF7A90,
        ),
        SubjectInfo(
            id = "pfi",
            code = "PH23107",
            name = "Physics for Information Science 1",
            shortName = "Physics",
            faculty = "Dr. P. Ganeshbabu (CC)",
            defaultRoom = "",
            credits = 3,
            colorHex = 0xFF7AA7FF,
        ),
        SubjectInfo(
            id = "eg",
            code = "ME23101",
            name = "Engineering Graphics",
            shortName = "EG",
            faculty = "Mr. P. Raja",
            defaultRoom = "",
            credits = 4,
            colorHex = 0xFFCE93D8,
        ),
        SubjectInfo(
            id = "progc",
            code = "CS23102",
            name = "Programming In C",
            shortName = "C/CS",
            faculty = "Mr. A. Dinesh",
            defaultRoom = "",
            credits = 3,
            colorHex = 0xFF6CE5B1,
        ),
        SubjectInfo(
            id = "csei",
            code = "EN23101",
            name = "Communication Skills For Engineers 1",
            shortName = "English",
            faculty = "Dr. R. Shanthi",
            defaultRoom = "",
            credits = 2,
            colorHex = 0xFF64B5F6,
        ),
        SubjectInfo(
            id = "phycmlab",
            code = "PH23105 / GE23103",
            name = "Physics / Civil & Mech Practices Lab",
            shortName = "PHY/CM LAB",
            faculty = "Dr. P. Ganeshbabu / Mr. M. Rajkannan / Mr. P. Raja",
            defaultRoom = "",
            credits = 2,
            colorHex = 0xFF64DFDF,
        ),
        SubjectInfo(
            id = "progclab",
            code = "CS23104",
            name = "Programming in C Laboratory",
            shortName = "PROG'C' LAB",
            faculty = "Mr. A. Dinesh",
            defaultRoom = "",
            credits = 2,
            colorHex = 0xFF80CBC4,
        ),
        SubjectInfo(
            id = "lib",
            code = "LIB",
            name = "Library Hour",
            shortName = "LIB",
            faculty = "Central Library",
            defaultRoom = "",
            credits = 0,
            colorHex = 0xFF9AA6BD,
        ),
    )

    fun createPaavaiPeriods(): List<ClassPeriod> {
        fun period(
            dayOrder: Int,
            num: Int,
            subjectId: String,
            start: String,
            end: String,
            isLab: Boolean = false,
        ): ClassPeriod {
            return ClassPeriod(
                id = "d${dayOrder}_p$num",
                dayOrder = dayOrder,
                periodNumber = num,
                subjectId = subjectId,
                startTime = start,
                endTime = end,
                room = "",
                isLab = isLab,
            )
        }

        return listOf(
            // Day Order I
            period(1, 1, "eg", "09:15", "10:05"),
            period(1, 2, "pfi", "10:05", "10:55"),
            period(1, 3, "phycmlab", "11:05", "12:40", isLab = true),
            period(1, 5, "progc", "13:40", "14:35"),
            period(1, 6, "csei", "14:35", "15:30"),
            period(1, 7, "mc", "15:40", "16:30"),

            // Day Order II
            period(2, 1, "mc", "09:15", "10:05"),
            period(2, 2, "csei", "10:05", "10:55"),
            period(2, 3, "progc", "11:05", "11:55"),
            period(2, 4, "pfi", "11:55", "12:40"),
            period(2, 5, "lib", "13:40", "14:35"),
            period(2, 6, "phycmlab", "14:35", "15:30", isLab = true),
            period(2, 7, "phycmlab", "15:40", "16:30", isLab = true),

            // Day Order III
            period(3, 1, "progc", "09:15", "10:05"),
            period(3, 2, "mc", "10:05", "10:55"),
            period(3, 3, "csei", "11:05", "12:40", isLab = true),
            period(3, 5, "mc", "13:40", "14:35"),
            period(3, 6, "tamil", "14:35", "15:30"),
            period(3, 7, "pfi", "15:40", "16:30"),

            // Day Order IV
            period(4, 1, "csei", "09:15", "10:05"),
            period(4, 2, "eg", "10:05", "10:55"),
            period(4, 3, "eg", "11:05", "12:40", isLab = true),
            period(4, 5, "pfi", "13:40", "14:35"),
            period(4, 6, "progc", "14:35", "15:30"),
            period(4, 7, "mc", "15:40", "16:30"),

            // Day Order V
            period(5, 1, "pfi", "09:15", "10:05"),
            period(5, 2, "mc", "10:05", "10:55"),
            period(5, 3, "csei", "11:05", "11:55"),
            period(5, 4, "progc", "11:55", "12:40"),
            period(5, 5, "tamil", "13:40", "14:35"),
            period(5, 6, "eg", "14:35", "15:30"),
            period(5, 7, "eg", "15:40", "16:30"),

            // Day Order VI
            period(6, 1, "mc", "09:15", "10:05"),
            period(6, 2, "progclab", "10:05", "10:55", isLab = true),
            period(6, 3, "progclab", "11:05", "12:40", isLab = true),
            period(6, 5, "csei", "13:40", "14:35"),
            period(6, 6, "pfi", "14:35", "15:30"),
            period(6, 7, "progc", "15:40", "16:30"),
        )
    }

    fun createPaavaiRoutineBlocks(): List<RoutineBlock> = listOf(
        RoutineBlock(
            id = "rt_bus_to",
            title = "Bus to College",
            startTime = "08:00",
            endTime = "09:00",
            category = TimeCategory.COMMUTE,
            locationHint = "Bus",
        ),
        RoutineBlock(
            id = "rt_break_am",
            title = "Morning Break",
            startTime = "10:55",
            endTime = "11:05",
            category = TimeCategory.LEISURE,
            locationHint = "College",
        ),
        RoutineBlock(
            id = "rt_lunch",
            title = "Lunch Break",
            startTime = "12:40",
            endTime = "13:40",
            category = TimeCategory.LEISURE,
            locationHint = "College",
        ),
        RoutineBlock(
            id = "rt_break_pm",
            title = "Afternoon Break",
            startTime = "15:30",
            endTime = "15:40",
            category = TimeCategory.LEISURE,
            locationHint = "College",
        ),
        RoutineBlock(
            id = "rt_bus_home",
            title = "Return Bus",
            startTime = "16:30",
            endTime = "18:30",
            category = TimeCategory.COMMUTE,
            locationHint = "Bus",
        ),
    )

    fun createPaavaiSyllabi(): List<SubjectSyllabus> = listOf(
        SubjectSyllabus(
            subjectId = "mc",
            courseTitle = "Matrices & Calculus (Maths / M&C)",
            totalPeriods = 60,
            units = listOf(
                SyllabusUnit(
                    id = "mc_u1",
                    unitNumber = 1,
                    title = "MATRICES",
                    topics = listOf(
                        topic("mc_u1_t1", "Characteristic equation"),
                        topic("mc_u1_t2", "Eigenvalues and Eigenvectors of a real matrix & Properties"),
                        topic("mc_u1_t3", "Statement and applications of Cayley-Hamilton theorem"),
                        topic("mc_u1_t4", "Diagonalisation of a real symmetric matrix by Similarity and Orthogonal transformation"),
                        topic("mc_u1_t5", "Quadratic form - Reduction to canonical form by orthogonal transformation"),
                        topic("mc_u1_t6", "Applications: Stretching of an elastic membrane"),
                    ),
                ),
                SyllabusUnit(
                    id = "mc_u2",
                    unitNumber = 2,
                    title = "DIFFERENTIAL CALCULUS",
                    topics = listOf(
                        topic("mc_u2_t1", "Limits and Continuity, properties of limit and classification of discontinuities"),
                        topic("mc_u2_t2", "Tangent problems"),
                        topic("mc_u2_t3", "Differentiation – Standard forms"),
                        topic("mc_u2_t4", "Successive differentiation and Leibnitz theorem"),
                        topic("mc_u2_t5", "Mean value theorem and Rolle’s theorem"),
                        topic("mc_u2_t6", "Applications: Maxima and Minima of functions of one variable"),
                    ),
                ),
                SyllabusUnit(
                    id = "mc_u3",
                    unitNumber = 3,
                    title = "FUNCTIONS OF SEVERAL VARIABLES",
                    topics = listOf(
                        topic("mc_u3_t1", "Partial derivatives"),
                        topic("mc_u3_t2", "Euler’s theorem for homogenous functions"),
                        topic("mc_u3_t3", "Total derivatives"),
                        topic("mc_u3_t4", "Differentiation of implicit functions – Jacobians"),
                        topic("mc_u3_t5", "Taylor’s expansion"),
                        topic("mc_u3_t6", "Applications: Maxima and minima of functions of two variables"),
                        topic("mc_u3_t7", "Lagrange’s method of undetermined multipliers"),
                    ),
                ),
                SyllabusUnit(
                    id = "mc_u4",
                    unitNumber = 4,
                    title = "INTEGRAL CALCULUS",
                    topics = listOf(
                        topic("mc_u4_t1", "Definite and indefinite integrals & Properties of integrals"),
                        topic("mc_u4_t2", "Methods of integration – Substitution method"),
                        topic("mc_u4_t3", "Integration by parts"),
                        topic("mc_u4_t4", "Bernoulli’s formula"),
                        topic("mc_u4_t5", "Reduction formulae involving exponential and trigonometric functions"),
                    ),
                ),
                SyllabusUnit(
                    id = "mc_u5",
                    unitNumber = 5,
                    title = "MULTIPLE INTEGRALS",
                    topics = listOf(
                        topic("mc_u5_t1", "Double integration – Cartesian and polar coordinates"),
                        topic("mc_u5_t2", "Change of order of integration"),
                        topic("mc_u5_t3", "Change of Variables"),
                        topic("mc_u5_t4", "Triple integration in Cartesian co-ordinates"),
                        topic("mc_u5_t5", "Area as double integral"),
                        topic("mc_u5_t6", "Volume as triple integral"),
                    ),
                ),
            ),
        ),
        SubjectSyllabus(
            subjectId = "csei",
            courseTitle = "Communication Skills For Engineers 1 (English)",
            totalPeriods = 30,
            units = listOf(
                SyllabusUnit(
                    id = "csei_u1",
                    unitNumber = 1,
                    title = "",
                    topics = listOf(
                        topic("csei_u1_t1", "Language focus - Word Formation - Prefix and suffix, Synonyms, Antonyms"),
                        topic("csei_u1_t2", "Reading - Sub-skills of Reading, Skimming, Scanning, inferring"),
                        topic("csei_u1_t3", "Writing - Description of Gadgets and Process"),
                        topic("csei_u1_t4", "Sounds in English"),
                    ),
                ),
                SyllabusUnit(
                    id = "csei_u2",
                    unitNumber = 2,
                    title = "",
                    topics = listOf(
                        topic("csei_u2_t1", "Language focus - Spelling - Homophones - Homonyms - Words used as Nouns and Verbs - Comparative Adjectives"),
                        topic("csei_u2_t2", "Reading - Extensive reading"),
                        topic("csei_u2_t3", "Letter writing - invitation; acceptance and declining letter - simple expressions"),
                    ),
                ),
                SyllabusUnit(
                    id = "csei_u3",
                    unitNumber = 3,
                    title = "",
                    topics = listOf(
                        topic("csei_u3_t1", "Language focus - Phrasal verbs - Acronyms - Abbreviations - Tenses; Use of Adjectives and Adverbs"),
                        topic("csei_u3_t2", "Reading - Note Making"),
                        topic("csei_u3_t3", "Writing - Paragraph Writing - compare and contrast, and Analytical, Discourse markers, travelogue"),
                    ),
                ),
                SyllabusUnit(
                    id = "csei_u4",
                    unitNumber = 4,
                    title = "",
                    topics = listOf(
                        topic("csei_u4_t1", "Language focus - Cause and Effect Expressions - Subject Verb Agreement - Wh questions - Yes or No questions"),
                        topic("csei_u4_t2", "Reading - Developing analytical skills, Deductive and inductive reasoning"),
                        topic("csei_u4_t3", "Writing - Instructions, Minutes of meeting"),
                    ),
                ),
                SyllabusUnit(
                    id = "csei_u5",
                    unitNumber = 5,
                    title = "",
                    topics = listOf(
                        topic("csei_u5_t1", "Language focus - Articles - Sentence Structures - Single line definition"),
                        topic("csei_u5_t2", "Reading - Interpreting visual information"),
                        topic("csei_u5_t3", "Writing - Flow Chart, Pie Chart, Bar Chart and Tabular column"),
                    ),
                ),
            ),
        ),
        SubjectSyllabus(
            subjectId = "cseilab",
            courseTitle = "Communication Lab",
            totalPeriods = 30,
            units = listOf(
                SyllabusUnit(
                    id = "cseilab_u1",
                    unitNumber = 1,
                    title = "LIST OF EXERCISES",
                    topics = listOf(
                        topic("cseilab_t1", "1. Self-Introduction and SWOT Analysis"),
                        topic("cseilab_t2", "2. JAM"),
                        topic("cseilab_t3", "3. Narration of a story or an incident"),
                        topic("cseilab_t4", "4. Tongue twisters"),
                        topic("cseilab_t5", "5. My day"),
                        topic("cseilab_t6", "6. Shadowing"),
                        topic("cseilab_t7", "7. Short speeches by adopting the speakers of your choice"),
                        topic("cseilab_t8", "8. Presentation Skills"),
                    ),
                ),
            ),
        ),
        SubjectSyllabus(
            subjectId = "progc",
            courseTitle = "Programming In C (C / CS)",
            totalPeriods = 45,
            units = listOf(
                SyllabusUnit(
                    id = "progc_u1",
                    unitNumber = 1,
                    title = "BASICS OF C PROGRAMMING",
                    topics = listOf(
                        topic("progc_u1_t1", "Introduction to programming paradigms & Applications of C Language"),
                        topic("progc_u1_t2", "Structure of C program"),
                        topic("progc_u1_t3", "Data Types, Constants, Enumeration Constants, Keywords"),
                        topic("progc_u1_t4", "Operators: Precedence and Associativity — Expressions"),
                        topic("progc_u1_t5", "Input/output statements & Assignment statements"),
                        topic("progc_u1_t6", "Decision making statements, Switch statement, Looping statements"),
                    ),
                ),
                SyllabusUnit(
                    id = "progc_u2",
                    unitNumber = 2,
                    title = "ARRAYS AND STRINGS",
                    topics = listOf(
                        topic("progc_u2_t1", "Introduction to Arrays - Declaration, Initialization"),
                        topic("progc_u2_t2", "One dimensional array & Two dimensional arrays"),
                        topic("progc_u2_t3", "String operations - Read, Write"),
                        topic("progc_u2_t4", "String Handling Functions - length, compare, concatenate, copy"),
                        topic("progc_u2_t5", "Array of Strings & Enumerated Data type"),
                    ),
                ),
                SyllabusUnit(
                    id = "progc_u3",
                    unitNumber = 3,
                    title = "FUNCTIONS AND POINTERS",
                    topics = listOf(
                        topic("progc_u3_t1", "Function definition - Function prototype, function call"),
                        topic("progc_u3_t2", "Built-in functions (string functions, math functions)"),
                        topic("progc_u3_t3", "Recursion Functions"),
                        topic("progc_u3_t4", "Pointers - Pointer operators, Pointer arithmetic"),
                        topic("progc_u3_t5", "Arrays and pointers, Array of pointers"),
                        topic("progc_u3_t6", "Parameter passing - Pass by value, Pass by reference"),
                    ),
                ),
                SyllabusUnit(
                    id = "progc_u4",
                    unitNumber = 4,
                    title = "STRUCTURES AND UNION",
                    topics = listOf(
                        topic("progc_u4_t1", "Structures - Definition, Declaration, Initialization"),
                        topic("progc_u4_t2", "Nesting of structures — Pointer and Structures"),
                        topic("progc_u4_t3", "Array of structures & Self-referential structures"),
                        topic("progc_u4_t4", "Union - Declaring unions, variables and pointers to unions, Access members, operations on union"),
                        topic("progc_u4_t5", "Storage classes"),
                    ),
                ),
                SyllabusUnit(
                    id = "progc_u5",
                    unitNumber = 5,
                    title = "THE PREPROCESSOR AND FILES",
                    topics = listOf(
                        topic("progc_u5_t1", "The C Preprocessor - Macro substitution"),
                        topic("progc_u5_t2", "Files - Why files, opening and closing a data file"),
                        topic("progc_u5_t3", "Reading and writing a data file, processing a data file"),
                        topic("progc_u5_t4", "Unformatted data files & Errors during File processing"),
                    ),
                ),
            ),
        ),
        SubjectSyllabus(
            subjectId = "pfi",
            courseTitle = "Physics for Information Science 1 (Physics)",
            totalPeriods = 45,
            units = listOf(
                SyllabusUnit(
                    id = "pfi_u1",
                    unitNumber = 1,
                    title = "ELECTRICAL PROPERTIES OF MATERIALS",
                    topics = listOf(
                        topic("pfi_u1_t1", "Conductors: Introduction & Merits/demerits of classical free electron theory"),
                        topic("pfi_u1_t2", "Quantum free electron theory - Fermi-Dirac distribution function & Effect of temperature"),
                        topic("pfi_u1_t3", "Density of energy states - Carrier concentration in metals"),
                        topic("pfi_u1_t4", "Superconductors: Introduction, Properties & BCS theory (Qualitative)"),
                        topic("pfi_u1_t5", "Type-I and Type-II Superconductors & High temperature superconductors"),
                        topic("pfi_u1_t6", "Applications - Magnetic Levitation & SQUID"),
                    ),
                ),
                SyllabusUnit(
                    id = "pfi_u2",
                    unitNumber = 2,
                    title = "SEMICONDUCTING MATERIALS",
                    topics = listOf(
                        topic("pfi_u2_t1", "Types of Semiconductors - Elemental and Compound semiconductor"),
                        topic("pfi_u2_t2", "Intrinsic semiconductor: Expressions for density of electrons, holes and carrier concentration"),
                        topic("pfi_u2_t3", "Fermi level - Variation of Fermi level with temperature"),
                        topic("pfi_u2_t4", "Electrical conductivity - Band gap determination"),
                        topic("pfi_u2_t5", "Extrinsic semiconductors: n-type and p-type semiconductors (No derivation)"),
                        topic("pfi_u2_t6", "Hall effect - Determination of Hall coefficient"),
                        topic("pfi_u2_t7", "Basics of P-N Junction diode - Applications: LED & Solar cell"),
                    ),
                ),
                SyllabusUnit(
                    id = "pfi_u3",
                    unitNumber = 3,
                    title = "LASER AND OPTICAL FIBER",
                    topics = listOf(
                        topic("pfi_u3_t1", "Laser: Characteristics, Stimulated absorption, spontaneous emission & stimulated emission"),
                        topic("pfi_u3_t2", "Population inversion & Pumping methods"),
                        topic("pfi_u3_t3", "Types of lasers - Nd-YAG, CO2 and semiconductor (Homo) lasers"),
                        topic("pfi_u3_t4", "Laser Applications: Cutting, Welding, Bar code scanner"),
                        topic("pfi_u3_t5", "Optical fiber: Principle, propagation of light, numerical aperture & acceptance angle"),
                        topic("pfi_u3_t6", "Types of optical fibers & Fiber optical communication system (block diagram)"),
                    ),
                ),
                SyllabusUnit(
                    id = "pfi_u4",
                    unitNumber = 4,
                    title = "MAGNETIC MATERIALS",
                    topics = listOf(
                        topic("pfi_u4_t1", "Introduction, Basic definitions & Classifications of dia, para, ferro"),
                        topic("pfi_u4_t2", "Domain theory of ferromagnetism & Energies involved in growth of magnetic domains"),
                        topic("pfi_u4_t3", "Hysteresis - Explanation of hysteresis curve based on domain theory"),
                        topic("pfi_u4_t4", "Soft and hard magnetic materials & Ferrites"),
                        topic("pfi_u4_t5", "Magneto resistance, Colossal Magneto Resistance & Giant magnetoresistance"),
                        topic("pfi_u4_t6", "Applications - Spintronics and devices"),
                    ),
                ),
                SyllabusUnit(
                    id = "pfi_u5",
                    unitNumber = 5,
                    title = "QUANTUM MECHANICS AND QUANTUM COMPUTING",
                    topics = listOf(
                        topic("pfi_u5_t1", "Wave particle duality - matter waves - de-Broglie wavelength"),
                        topic("pfi_u5_t2", "Wave function - Physical significance & Einstein photoelectric effect"),
                        topic("pfi_u5_t3", "Schrodinger’s time independent and time dependent equations"),
                        topic("pfi_u5_t4", "Applications: Particle in one dimensional box - degenerate and non-degenerate states"),
                        topic("pfi_u5_t5", "Quantum Computing: Introduction, Quantum bits, Bloch sphere representation of a qubit, multiple qubits"),
                        topic("pfi_u5_t6", "Quantum Circuits: Single qubit gates - X, Y, Z, Hadamard gate & Multiple qubit Controlled NOT gate"),
                    ),
                ),
            ),
        ),
        SubjectSyllabus(
            subjectId = "phylab",
            courseTitle = "Physics Laboratory",
            totalPeriods = 0,
            units = emptyList(),
        ),
        SubjectSyllabus(
            subjectId = "egeblab",
            courseTitle = "EG and EB Laboratory",
            totalPeriods = 0,
            units = emptyList(),
        ),
    )

    fun createDefaultDailyHabits(): List<DailyHabit> = listOf(
        DailyHabit(
            id = "habit_workouts",
            title = "Workouts",
            subtitle = "Home workout routine (6 exercises)",
            location = TaskLocation.HOME,
            linkedFeature = "WORKOUT",
        ),
        DailyHabit(
            id = "habit_medications",
            title = "Medications",
            subtitle = "Daily medications",
            location = TaskLocation.HOME,
        ),
        DailyHabit(
            id = "habit_nasal_spray",
            title = "Nasal Spray",
            subtitle = "Daily nasal spray",
            location = TaskLocation.HOME,
        ),
    )

    fun createDefaultFoodCatalog(): List<FoodItem> = listOf(
        FoodItem(
            id = "food_idli_sambar",
            name = "Idli & Sambar",
            calories = 240,
            proteinGrams = 8,
            servingLabel = "3 pcs + sambar",
            healthTag = FoodHealthTag.HEALTHY,
            isCommonlyEaten = true,
        ),
        FoodItem(
            id = "food_rice_meals",
            name = "Rice, Dal & Curd Meals",
            calories = 520,
            proteinGrams = 14,
            servingLabel = "1 plate",
            healthTag = FoodHealthTag.HEALTHY,
            isCommonlyEaten = true,
        ),
        FoodItem(
            id = "food_boiled_eggs",
            name = "Boiled Eggs",
            calories = 155,
            proteinGrams = 13,
            servingLabel = "2 eggs",
            healthTag = FoodHealthTag.HEALTHY,
            isCommonlyEaten = true,
        ),
        FoodItem(
            id = "food_chapati_curry",
            name = "Chapati & Veg Curry",
            calories = 340,
            proteinGrams = 10,
            servingLabel = "2 pcs + curry",
            healthTag = FoodHealthTag.HEALTHY,
            isCommonlyEaten = true,
        ),
        FoodItem(
            id = "food_fast_snack",
            name = "Fried Snacks / Fast Food",
            calories = 380,
            proteinGrams = 4,
            servingLabel = "1 serving",
            healthTag = FoodHealthTag.UNHEALTHY,
            isCommonlyEaten = false,
        ),
    )

    fun createDefaultWorkoutExercises(): List<WorkoutExercise> = listOf(
        WorkoutExercise(
            id = "wo_squats",
            name = "Squats",
            targetSpec = "12-15 reps",
            notes = "Controlled depth, chest up",
        ),
        WorkoutExercise(
            id = "wo_reverse_lunges",
            name = "Reverse lunges",
            targetSpec = "10 per leg",
            notes = "Alternate legs steadily",
        ),
        WorkoutExercise(
            id = "wo_glute_bridges",
            name = "Glute bridges",
            targetSpec = "15 reps",
            notes = "Squeeze and pause 1s at the top",
        ),
        WorkoutExercise(
            id = "wo_pushups",
            name = "Push-ups (knees if needed)",
            targetSpec = "As many as you can with good form",
            notes = "Keep core tight and stop before form breaks",
        ),
        WorkoutExercise(
            id = "wo_plank",
            name = "Plank",
            targetSpec = "20-40 seconds, adding 5 seconds each week",
            notes = "Straight line from shoulders to heels",
            isTimerBased = true,
            defaultSeconds = 30,
        ),
        WorkoutExercise(
            id = "wo_climbers_crunches",
            name = "Mountain climbers or bicycle crunches",
            targetSpec = "20 reps",
            notes = "Pick either variation",
        ),
    )

    fun createDefaultData(today: LocalDate = LocalDate.now()): FollowUpAppData {
        val subjects = createPaavaiSubjects()
        val periods = createPaavaiPeriods()
        val routineBlocks = createPaavaiRoutineBlocks()
        val syllabi = createPaavaiSyllabi()

        val zonePoints = listOf(
            LocationZonePoint(TaskLocation.HOME, "Home Area", 0.0, 0.0, 300f, isConfigured = false),
            LocationZonePoint(TaskLocation.COLLEGE, "College Campus", 0.0, 0.0, 400f, isConfigured = false),
            LocationZonePoint(TaskLocation.BUS, "Bus (08:00–09:00 & 16:30–19:00 or >18 km/h)", 0.0, 0.0, 400f, isConfigured = false),
        )

        return FollowUpAppData(
            config = DayOrderConfig(
                cycleLength = 6,
                anchorDateIso = today.toString(),
                anchorDayOrder = 1,
                includeSaturday = true,
                collegeLeaveRule = CollegeLeaveCycleRule.ROTATE_ADVANCE,
                examPauseMode = ExamPauseMode.NONE,
                examStartDateIso = "",
                examEndDateIso = "",
                attendanceTargetPercent = 75,
                manualAttendancePercent = 100.0,
            ),
            subjects = subjects,
            periods = periods,
            routineBlocks = routineBlocks,
            attendanceRecords = emptyMap(),
            exams = emptyList(),
            examGapSchedules = emptyMap(),
            calendarNotes = emptyList(),
            todos = emptyList(),
            dailyHabits = createDefaultDailyHabits(),
            foodCatalog = createDefaultFoodCatalog(),
            foodLogs = emptyList(),
            workoutExercises = createDefaultWorkoutExercises(),
            workoutHistoryDates = emptyList(),
            expenseConfig = ExpenseEngine.createDefaultExpenseConfig(today.toString().take(7)),
            expenseEntries = listOf(ExpenseEngine.createMonthlyDadEntry(today.toString().take(7), 1000.0)),
            timeLogs = emptyList(),
            activeTimer = ActiveTimerState(),
            currentWidgetActivity = TimeCategory.STUDY,
            syllabi = syllabi,
            sharedNotes = emptyList(),
            journalEntries = emptyList(),
            classmates = emptyList(),
            activeLocation = TaskLocation.HOME,
            gpsAutoTrackingEnabled = false,
            zonePoints = zonePoints,
            locationTimeWindows = LocationTimeWindows(),
        )
    }
}
