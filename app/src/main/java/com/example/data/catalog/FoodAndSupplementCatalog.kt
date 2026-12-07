package com.example.data.catalog

import kotlin.math.roundToInt

data class FoodItemTemplate(
    val id: String,
    val nameFa: String,
    val categoryFa: String,
    val kcalPer100g: Double,
    val proteinPer100g: Double,
    val carbsPer100g: Double,
    val fatsPer100g: Double,
    val defaultGrams: Int = 100,
    val hintFa: String = "بر اساس گرم"
) {
    fun calculateForGrams(grams: Int): CalculatedMacros {
        val factor = grams.coerceIn(1, 3000) / 100.0
        return CalculatedMacros(
            calories = (kcalPer100g * factor).roundToInt(),
            protein = (proteinPer100g * factor).roundToInt(),
            carbs = (carbsPer100g * factor).roundToInt(),
            fats = (fatsPer100g * factor).roundToInt()
        )
    }
}

data class CalculatedMacros(
    val calories: Int,
    val protein: Int,
    val carbs: Int,
    val fats: Int
)

data class SupplementTemplate(
    val nameFa: String,
    val categoryFa: String,
    val defaultDosage: String,
    val defaultTimingFa: String,
    val defaultHour: Int,
    val defaultMinute: Int,
    val notesFa: String
)

object FoodAndSupplementCatalog {

    val foodCategories = listOf(
        "همه",
        "پروتئین",
        "کربوهیدرات",
        "لبنیات و تخم‌مرغ",
        "چربی سالم و میوه"
    )

    val commonFoods: List<FoodItemTemplate> = listOf(
        // پروتئین‌ها
        FoodItemTemplate("chicken_grilled", "سینه مرغ گریل‌شده", "پروتئین", 165.0, 31.0, 0.0, 3.6, 150),
        FoodItemTemplate("chicken_boiled", "سینه مرغ آب‌پز", "پروتئین", 150.0, 29.0, 0.0, 3.2, 150),
        FoodItemTemplate("chicken_thigh", "ران مرغ بدون پوست پخته", "پروتئین", 195.0, 24.5, 0.0, 10.2, 150),
        FoodItemTemplate("beef_lean", "گوشت گوساله لخم (راسته)", "پروتئین", 215.0, 27.0, 0.0, 11.5, 150),
        FoodItemTemplate("salmon", "ماهی سالمون / قزل‌آلا گریل", "پروتئین", 206.0, 22.0, 0.0, 12.4, 150),
        FoodItemTemplate("tuna", "ماهی تن (بدون روغن)", "پروتئین", 116.0, 25.5, 0.0, 1.0, 120),
        FoodItemTemplate("whey", "پروتئین وی (پودر)", "پروتئین", 385.0, 78.0, 8.0, 4.5, 30, "۱ اسکوپ ≈ ۳۰ گرم"),

        // لبنیات و تخم‌مرغ
        FoodItemTemplate("egg_whole_boiled", "تخم‌مرغ کامل آب‌پز", "لبنیات و تخم‌مرغ", 155.0, 13.0, 1.1, 11.0, 100, "هر عدد ≈ ۵۰ تا ۶۰ گرم"),
        FoodItemTemplate("egg_white", "سفیده تخم‌مرغ پخته", "لبنیات و تخم‌مرغ", 52.0, 11.0, 0.7, 0.2, 120, "هر سفیده ≈ ۳۵ گرم"),
        FoodItemTemplate("greek_yogurt", "ماست یونانی / ایسلندی", "لبنیات و تخم‌مرغ", 73.0, 10.0, 3.8, 1.8, 150),
        FoodItemTemplate("lowfat_milk", "شیر کم‌چرب", "لبنیات و تخم‌مرغ", 46.0, 3.4, 4.9, 1.5, 250, "۱ لیوان ≈ ۲۵۰ گرم"),
        FoodItemTemplate("cottage_cheese", "پنیر کم‌چرب / کاتیج", "لبنیات و تخم‌مرغ", 98.0, 11.1, 3.4, 4.3, 60),

        // کربوهیدرات‌ها
        FoodItemTemplate("potato_boiled", "سیب‌زمینی آب‌پز", "کربوهیدرات", 87.0, 1.9, 20.1, 0.1, 200),
        FoodItemTemplate("potato_baked", "سیب‌زمینی تنوری", "کربوهیدرات", 93.0, 2.5, 21.0, 0.1, 200),
        FoodItemTemplate("rice_white", "برنج سفید کته پخته", "کربوهیدرات", 130.0, 2.7, 28.2, 0.3, 200),
        FoodItemTemplate("rice_brown", "برنج قهوه‌ای پخته", "کربوهیدرات", 112.0, 2.6, 23.5, 0.9, 200),
        FoodItemTemplate("oats", "جو دوسر پرک (خشک)", "کربوهیدرات", 389.0, 16.9, 66.3, 6.9, 60),
        FoodItemTemplate("sangak", "نان سنگک / نان سبوس‌دار", "کربوهیدرات", 250.0, 8.5, 50.0, 1.4, 80, "یک کف دست ≈ ۳۰ گرم"),
        FoodItemTemplate("lentils", "عدسی پخته", "کربوهیدرات", 116.0, 9.0, 20.1, 0.4, 200),
        FoodItemTemplate("pasta_cooked", "ماکارونی / پاستا پخته", "کربوهیدرات", 131.0, 5.0, 25.0, 1.1, 180),

        // چربی سالم و میوه
        FoodItemTemplate("almonds", "مغز بادام درختی", "چربی سالم و میوه", 579.0, 21.1, 21.6, 49.9, 25),
        FoodItemTemplate("peanut_butter", "کره بادام‌زمینی طبیعی", "چربی سالم و میوه", 588.0, 25.0, 20.0, 50.0, 20, "۱ قاشق غذاخوری ≈ ۱۶ گرم"),
        FoodItemTemplate("olive_oil", "روغن زیتون فرابکر", "چربی سالم و میوه", 884.0, 0.0, 0.0, 100.0, 10, "۱ قاشق غذاخوری ≈ ۱۳ گرم"),
        FoodItemTemplate("banana", "موز", "چربی سالم و میوه", 89.0, 1.1, 22.8, 0.3, 120, "۱ عدد متوسط ≈ ۱۲۰ گرم"),
        FoodItemTemplate("apple", "سیب درختی", "چربی سالم و میوه", 52.0, 0.3, 13.8, 0.2, 150)
    )

    val commonSupplements: List<SupplementTemplate> = listOf(
        SupplementTemplate("پروتئین وی (Whey)", "مکمل ورزشی", "۱ اسکوپ (۳۰ گرم)", "بلافاصله بعد تمرین", 18, 30, "همراه آب برای ریکاوری سریع عضله"),
        SupplementTemplate("کراتین مونوهیدرات", "مکمل ورزشی", "۵ گرم", "بعد تمرین یا روزانه ثابت", 19, 0, "مصرف روزانه همراه با حداقل ۲ لیوان آب"),
        SupplementTemplate("مولتی‌ویتامین مینرال", "ویتامین و قرص", "۱ عدد قرص", "همراه صبحانه", 8, 30, "همراه وعده صبحانه برای جذب بهتر ویتامین‌های محلول در چربی"),
        SupplementTemplate("امگا ۳ (روغن ماهی)", "ویتامین و قرص", "۱ سافت‌ژل (۱۰۰۰mg)", "همراه ناهار", 13, 30, "کاهش التهاب مفاصل و بهبود ریکاوری"),
        SupplementTemplate("ویتامین D3", "ویتامین و قرص", "۱ عدد پرل", "همراه ناهار", 14, 0, "بهتر است همراه غذای حاوی چربی سالم مصرف شود"),
        SupplementTemplate("زینک و منیزیم (ZMA)", "ویتامین و قرص", "۱ کپسول", "۳۰ دقیقه قبل خواب", 22, 30, "بهبود کیفیت خواب عمیق و ریکاوری شبانه"),
        SupplementTemplate("کافئین / پمپ (Pre-Workout)", "قبل تمرین", "۱ اسکوپ / ۲۰۰mg", "۲۰ دقیقه قبل تمرین", 16, 45, "افزایش تمرکز و انرژی؛ در ساعات پایانی شب مصرف نشود"),
        SupplementTemplate("BCAA / EAA", "مکمل ورزشی", "۱ اسکوپ (۱۰ گرم)", "حین تمرین", 17, 15, "حل در آب سرد و نوشیدن جرعه‌جرعه در طول تمرین")
    )

    val supplementTimingOptions = listOf(
        "ناشتا",
        "همراه صبحانه",
        "قبل تمرین",
        "حین تمرین",
        "بعد تمرین",
        "همراه ناهار",
        "همراه شام",
        "قبل خواب"
    )
}
