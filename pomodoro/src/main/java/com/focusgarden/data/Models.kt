package com.focusgarden.data

data class ShopItem(
    val id: String,
    val name: String,
    val emoji: String,
    val category: String,
    val price: Int,
    val bonusPercent: Int = 0,
)

data class Snapshot(
    val focusCount: Int = 0,
    val totalFocusMin: Int = 0,
    val streakCurrent: Int = 0,
    val streakBest: Int = 0,
    val leavesTotal: Int = 0,
    val level: Int = 1,
    val purchasedCount: Int = 0,
    val ownedIds: Set<String> = emptySet(),
    val longestMin: Int = 0,
    val nightFocus: Int = 0,
    val earlyFocus: Int = 0,
    val breakCount: Int = 0,
    val themesTried: Int = 0,
) {
    val ownedCount: Int get() = ownedIds.size
    val allOwned: Boolean get() = ownedIds.size >= ShopCatalog.items.size
}

data class AchievementDef(
    val id: String,
    val title: String,
    val desc: String,
    val icon: String,
    val progress: (Snapshot) -> Float,
)

object Leveling {
    fun xpForNext(level: Int) = 100 + (level - 1) * 50

    fun levelInfo(totalXp: Int): Pair<Int, Int> {
        var lvl = 1
        var rest = totalXp
        while (rest >= xpForNext(lvl) && lvl < 999) {
            rest -= xpForNext(lvl)
            lvl++
        }
        return lvl to rest
    }

    fun title(level: Int): String {
        val titles = listOf("Росток", "Кустик", "Садовник", "Садовничек-волшебник", "Хранитель сада", "Друид", "Легенда сада")
        return titles[((level - 1) / 5).coerceIn(0, titles.size - 1)]
    }
}

object ShopCatalog {
    const val CAT_PLANTS = "Растения"
    const val CAT_COZY = "Уют"
    const val CAT_PETS = "Питомцы"
    const val CAT_LIGHT = "Свет"
    const val CAT_WATER = "Вода"
    const val CAT_MAGIC = "Магия"

    val categories = listOf(CAT_PLANTS, CAT_COZY, CAT_PETS, CAT_LIGHT, CAT_WATER, CAT_MAGIC)

    val items = listOf(
        ShopItem("sprout", "Росток", "🌱", CAT_PLANTS, 15),
        ShopItem("clover", "Клевер удачи", "🍀", CAT_PLANTS, 40, 2),
        ShopItem("cactus", "Кактус", "🌵", CAT_PLANTS, 60),
        ShopItem("sunflower", "Подсолнух", "🌻", CAT_PLANTS, 90, 3),
        ShopItem("bonsai", "Бонсай", "🎋", CAT_PLANTS, 140, 5),
        ShopItem("sakura", "Сакура", "🌸", CAT_PLANTS, 220, 8),
        ShopItem("palm", "Пальма", "🌴", CAT_PLANTS, 320, 10),
        ShopItem("mushroom", "Светящийся гриб", "🍄", CAT_PLANTS, 450, 12),

        ShopItem("candle", "Свеча", "🕯️", CAT_COZY, 30),
        ShopItem("tea", "Чай", "☕", CAT_COZY, 55, 2),
        ShopItem("book", "Книжка", "📚", CAT_COZY, 80),
        ShopItem("pillow", "Подушка", "🛋️", CAT_COZY, 120, 3),
        ShopItem("blanket", "Плед", "🧣", CAT_COZY, 180, 4),
        ShopItem("hammock", "Гамак", "🪢", CAT_COZY, 300, 6),
        ShopItem("fireplace", "Камин", "🔥", CAT_COZY, 480, 10),

        ShopItem("ladybug", "Божья коровка", "🐞", CAT_PETS, 70),
        ShopItem("bunny", "Кролик", "🐇", CAT_PETS, 160, 4),
        ShopItem("cat", "Котик", "🐈", CAT_PETS, 280, 6),
        ShopItem("turtle", "Черепаха", "🐢", CAT_PETS, 350, 8),
        ShopItem("parrot", "Попугай", "🦜", CAT_PETS, 520, 10),
        ShopItem("dog", "Пёсик", "🐕", CAT_PETS, 700, 12),

        ShopItem("lantern", "Фонарик", "🏮", CAT_LIGHT, 50),
        ShopItem("garland", "Гирлянда", "🪔", CAT_LIGHT, 130, 3),
        ShopItem("lamp", "Лава-лампа", "💡", CAT_LIGHT, 260, 5),
        ShopItem("stars", "Звёзды", "⭐", CAT_LIGHT, 400, 8),

        ShopItem("pond", "Пруд", "💧", CAT_WATER, 200),
        ShopItem("fountain", "Фонтан", "⛲", CAT_WATER, 380, 6),
        ShopItem("whale", "Кит в пруду", "🐳", CAT_WATER, 800, 15),

        ShopItem("sparkle", "Искорки", "✨", CAT_MAGIC, 110, 2),
        ShopItem("rainbow", "Радуга", "🌈", CAT_MAGIC, 600, 10),
        ShopItem("planet", "Маленькая планета", "🪐", CAT_MAGIC, 1000, 20),
    )

    fun byId(id: String) = items.firstOrNull { it.id == id }
}

object Achievements {
    val all: List<AchievementDef> = buildList {
        add(AchievementDef("first_focus", "Первый росток", "Заверши первый фокус-сессию", "🌱") { it.focusCount / 1f })
        add(AchievementDef("focus_5", "Разогрев", "5 завершённых фокусов", "🍅") { (it.focusCount / 5f).coerceAtMost(1f) })
        add(AchievementDef("focus_10", "Втянулся", "10 завершённых фокусов", "⏱️") { (it.focusCount / 10f).coerceAtMost(1f) })
        add(AchievementDef("focus_25", "Серебряный таймер", "25 завершённых фокусов", "🥈") { (it.focusCount / 25f).coerceAtMost(1f) })
        add(AchievementDef("focus_50", "Золотой таймер", "50 завершённых фокусов", "🥇") { (it.focusCount / 50f).coerceAtMost(1f) })
        add(AchievementDef("focus_100", "Сотка", "100 завершённых фокусов", "💯") { (it.focusCount / 100f).coerceAtMost(1f) })
        add(AchievementDef("focus_250", "Фокус-машина", "250 завершённых фокусов", "🤖") { (it.focusCount / 250f).coerceAtMost(1f) })

        add(AchievementDef("min_60", "Час фокуса", "60 минут суммарного фокуса", "1️⃣") { (it.totalFocusMin / 60f).coerceAtMost(1f) })
        add(AchievementDef("min_300", "Пять часов тишины", "300 минут суммарного фокуса", "🎧") { (it.totalFocusMin / 300f).coerceAtMost(1f) })
        add(AchievementDef("min_600", "Марафонец", "600 минут суммарного фокуса", "🏃") { (it.totalFocusMin / 600f).coerceAtMost(1f) })
        add(AchievementDef("min_1500", "Полдня продуктивности", "1500 минут суммарного фокуса", "🏔️") { (it.totalFocusMin / 1500f).coerceAtMost(1f) })
        add(AchievementDef("min_3000", "50 часов глубины", "3000 минут суммарного фокуса", "🌌") { (it.totalFocusMin / 3000f).coerceAtMost(1f) })

        add(AchievementDef("streak_2", "Два дня подряд", "Серия 2 дня", "🔥") { (it.streakBest / 2f).coerceAtMost(1f) })
        add(AchievementDef("streak_3", "Тройной удар", "Серия 3 дня", "⚡") { (it.streakBest / 3f).coerceAtMost(1f) })
        add(AchievementDef("streak_7", "Неделя силы", "Серия 7 дней", "🗓️") { (it.streakBest / 7f).coerceAtMost(1f) })
        add(AchievementDef("streak_14", "Две недели дисциплины", "Серия 14 дней", "🛡️") { (it.streakBest / 14f).coerceAtMost(1f) })
        add(AchievementDef("streak_30", "Месяц стали", "Серия 30 дней", "🗡️") { (it.streakBest / 30f).coerceAtMost(1f) })

        add(AchievementDef("leaves_100", "Первый урожай", "Собери 100 листиков", "🍃") { (it.leavesTotal / 100f).coerceAtMost(1f) })
        add(AchievementDef("leaves_500", "Листопад", "Собери 500 листиков", "🍂") { (it.leavesTotal / 500f).coerceAtMost(1f) })
        add(AchievementDef("leaves_2000", "Лес листиков", "Собери 2000 листиков", "🌳") { (it.leavesTotal / 2000f).coerceAtMost(1f) })
        add(AchievementDef("leaves_10000", "Вечнозелёный", "Собери 10000 листиков", "🌲") { (it.leavesTotal / 10000f).coerceAtMost(1f) })

        add(AchievementDef("level_5", "Крепкий кустик", "Достигни 5 уровня", "🌿") { (it.level / 5f).coerceAtMost(1f) })
        add(AchievementDef("level_10", "Уверенный садовник", "Достигни 10 уровня", "👨‍🌾") { (it.level / 10f).coerceAtMost(1f) })
        add(AchievementDef("level_20", "Друид", "Достигни 20 уровня", "🧙") { (it.level / 20f).coerceAtMost(1f) })

        add(AchievementDef("buy_1", "Первая покупка", "Купи что-нибудь для сада", "🛍️") { (it.purchasedCount / 1f).coerceAtMost(1f) })
        add(AchievementDef("buy_3", "Обустраиваюсь", "3 вещи в саду", "🪴") { (it.purchasedCount / 3f).coerceAtMost(1f) })
        add(AchievementDef("buy_7", "Дизайнер сада", "7 вещей в саду", "🎨") { (it.purchasedCount / 7f).coerceAtMost(1f) })
        add(AchievementDef("buy_15", "Коллекционер уюта", "15 вещей в саду", "💎") { (it.purchasedCount / 15f).coerceAtMost(1f) })
        add(AchievementDef("buy_all", "Идеальный сад", "Купи все вещи", "🏆") { if (it.allOwned) 1f else it.ownedCount / ShopCatalog.items.size.toFloat() })

        add(AchievementDef("pets_1", "Новый друг", "Заведи питомца", "🐾") { if (it.ownedIds.any { id -> ShopCatalog.byId(id)?.category == ShopCatalog.CAT_PETS }) 1f else 0f })
        add(AchievementDef("plants_5", "Ботаник", "5 растений в саду", "🌷") { val n = it.ownedIds.count { id -> ShopCatalog.byId(id)?.category == ShopCatalog.CAT_PLANTS }; (n / 5f).coerceAtMost(1f) })

        add(AchievementDef("marathon_45", "Длинный забег", "Заверши фокус 45+ минут", "🧘") { (it.longestMin / 45f).coerceAtMost(1f) })
        add(AchievementDef("marathon_60", "Час дзена", "Заверши фокус 60+ минут", "🧠") { (it.longestMin / 60f).coerceAtMost(1f) })

        add(AchievementDef("night_owl", "Ночная сова", "Фокус после 23:00", "🦉") { (it.nightFocus / 1f).coerceAtMost(1f) })
        add(AchievementDef("early_bird", "Ранняя пташка", "Фокус с 5:00 до 7:59", "🐦") { (it.earlyFocus / 1f).coerceAtMost(1f) })
        add(AchievementDef("breathe_10", "Дыши глубже", "10 завершённых перерывов", "🌬️") { (it.breakCount / 10f).coerceAtMost(1f) })
        add(AchievementDef("breathe_50", "Мастер перерывов", "50 завершённых перерывов", "🍃") { (it.breakCount / 50f).coerceAtMost(1f) })
        add(AchievementDef("stylist", "Стилист", "Попробуй 3 разные темы", "🎭") { (it.themesTried / 3f).coerceAtMost(1f) })
    }

    fun byId(id: String) = all.firstOrNull { it.id == id }
}
