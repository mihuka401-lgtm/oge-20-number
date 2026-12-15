package com.example.data

enum class OgeCategory(val title: String) {
    ALL("Все типы"),
    SUBSTITUTION("Подстановка"),
    ADDITION("Сложение"),
    FACTORING("Множители"),
    RATIONAL("Дроби и ОДЗ"),
    SYMMETRIC("Замена"),
    RADICAL("С корнем")
}

data class OgePreset(
    val id: String,
    val title: String,
    val eq1: String,
    val eq2: String,
    val category: OgeCategory,
    val badge: String,
    val tip: String
)

object OgeTaskBank {
    val presets: List<OgePreset> = listOf(
        OgePreset(
            id = "fipi_add_1",
            title = "Классика ФИПИ (одинаковая квадратичная часть)",
            eq1 = "5x² + y² = 61",
            eq2 = "15x² + 3y² = 61x",
            category = OgeCategory.ADDITION,
            badge = "Хит ОГЭ",
            tip = "Умножьте 1-е уравнение на 3 и вычтите из 2-го — квадраты сразу уйдут!"
        ),
        OgePreset(
            id = "fipi_add_2",
            title = "Исключение 2-й степени сложением",
            eq1 = "x² + 3y² = 31",
            eq2 = "2x² + 6y² = 31x",
            category = OgeCategory.ADDITION,
            badge = "ФИПИ",
            tip = "Умножьте 1-е уравнение на 2 и вычтите из 2-го, чтобы найти x."
        ),
        OgePreset(
            id = "fipi_add_3",
            title = "Квадраты разностей",
            eq1 = "(x - 4)² + (y - 3)² = 25",
            eq2 = "(x - 4)² - (y - 3)² = 7",
            category = OgeCategory.ADDITION,
            badge = "Красивое",
            tip = "Сложите уравнения: (y - 3)² взаимно уничтожится."
        ),
        OgePreset(
            id = "fipi_add_4",
            title = "Разноимённые коэффициенты при y",
            eq1 = "2x² - y = 14",
            eq2 = "3x² + y = 31",
            category = OgeCategory.ADDITION,
            badge = "Базовый №20",
            tip = "Сложите два уравнения, чтобы сразу исключить y."
        ),
        OgePreset(
            id = "fipi_sub_1",
            title = "Подстановка квадратного выражения",
            eq1 = "y = x² - 3",
            eq2 = "2x² - y = 6",
            category = OgeCategory.SUBSTITUTION,
            badge = "Базовый №20",
            tip = "Подставьте выражение для y во второе уравнение."
        ),
        OgePreset(
            id = "fipi_sub_2",
            title = "Линейное + уравнение окружности",
            eq1 = "x - y = 1",
            eq2 = "x² + y² = 25",
            category = OgeCategory.SUBSTITUTION,
            badge = "Классика",
            tip = "Выразите x = y + 1 и подставьте во второе уравнение."
        ),
        OgePreset(
            id = "fipi_sub_3",
            title = "Произведение и линейная связь",
            eq1 = "x + 2y = 7",
            eq2 = "x·y = 6",
            category = OgeCategory.SUBSTITUTION,
            badge = "Базовый №20",
            tip = "Выразите x = 7 - 2y и подставьте в произведение."
        ),
        OgePreset(
            id = "fipi_sub_4",
            title = "Линейная связь с квадратом",
            eq1 = "3x - y = 2",
            eq2 = "x² - 4x + y = 2",
            category = OgeCategory.SUBSTITUTION,
            badge = "ФИПИ",
            tip = "Выразите y = 3x - 2 и получите квадратное уравнение относительно x."
        ),
        OgePreset(
            id = "fipi_fact_1",
            title = "Произведение скобок равно нулю",
            eq1 = "(x - 2)(y + 3) = 0",
            eq2 = "x² + y² = 13",
            category = OgeCategory.FACTORING,
            badge = "Совокупность",
            tip = "Произведение равно 0, если x - 2 = 0 или y + 3 = 0."
        ),
        OgePreset(
            id = "fipi_fact_2",
            title = "Разность квадратов",
            eq1 = "x² - y² = 0",
            eq2 = "x + 2y = 6",
            category = OgeCategory.FACTORING,
            badge = "ФИПИ",
            tip = "Разложите (x - y)(x + y) = 0 и рассмотрите два случая."
        ),
        OgePreset(
            id = "fipi_fact_3",
            title = "Скобки с коэффициентами",
            eq1 = "(x + 2y)(x - y) = 0",
            eq2 = "x² + y² = 20",
            category = OgeCategory.FACTORING,
            badge = "Повышенный",
            tip = "Разделите систему на две ветви: x = -2y и x = y."
        ),
        OgePreset(
            id = "fipi_rat_1",
            title = "Сумма обратных величин",
            eq1 = "1/x + 1/y = 5/6",
            eq2 = "x + y = 5",
            category = OgeCategory.RATIONAL,
            badge = "ОДЗ",
            tip = "Не забудьте указать ОДЗ: x ≠ 0, y ≠ 0."
        ),
        OgePreset(
            id = "fipi_rat_2",
            title = "Дробно-рациональная с подстановкой",
            eq1 = "(x - 2)/(y + 1) = 1",
            eq2 = "x² + y² = 10",
            category = OgeCategory.RATIONAL,
            badge = "ОДЗ",
            tip = "Обязательно проверьте условие y + 1 ≠ 0 после нахождения корней."
        ),
        OgePreset(
            id = "fipi_sym_1",
            title = "Симметрическая система (сумма и произведение)",
            eq1 = "x + y + x·y = 11",
            eq2 = "x²y + xy² = 30",
            category = OgeCategory.SYMMETRIC,
            badge = "Повышенный",
            tip = "Сделайте замену u = x + y, v = xy и примените теорему Виета."
        ),
        OgePreset(
            id = "fipi_sym_2",
            title = "Сумма квадратов и сумма",
            eq1 = "x² + y² = 29",
            eq2 = "x + y = 7",
            category = OgeCategory.SYMMETRIC,
            badge = "Классика",
            tip = "Используйте x² + y² = (x + y)² - 2xy или прямую подстановку."
        ),
        OgePreset(
            id = "fipi_rad_1",
            title = "Иррациональная с отбором корней",
            eq1 = "√(x - 1) = y - 1",
            eq2 = "x + y = 4",
            category = OgeCategory.RADICAL,
            badge = "ОДЗ + отбор",
            tip = "Один из корней отсеивается условием y - 1 ≥ 0!"
        ),
        OgePreset(
            id = "fipi_rad_2",
            title = "Корень равен числу",
            eq1 = "√(2x + y) = 3",
            eq2 = "x² - y = 2",
            category = OgeCategory.RADICAL,
            badge = "С корнем",
            tip = "Возведите первое уравнение в квадрат: 2x + y = 9."
        )
    )
}
