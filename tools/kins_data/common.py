"""Тексти рушія рас, спільні для всіх."""
TEXT = {
    'cooling': 'Ще %s с', 'time.left': 'Лишилося', 'stand': 'Стань на землю', 'note.creative': 'Не в творчому режимі',
    'slain': '%s: %s із %s', 'not_yet': 'Спершу %s', 'wrong_order': 'Не той порядок, усе згасло', 'wrong_item': 'Не та річ', 'wrong_answer': 'Ні, подумай ще',
    'click_answer': 'Натисни, щоб відповісти', 'closer': 'Підійди ближче', 'kill_first': 'Спершу здолай ворогів', 'false_trail': 'Хибний слід, це засідка!', 'ambush': 'Засідка!',
    'night_only': 'Починай уночі', 'nether_only': 'Починай у Незері', 'end_only': 'Починай в Енді', 'full_moon_only': 'Починай уночі в повню',
    'burns': 'Вогонь зачепив тебе: %s із 3', 'wait': 'Зачекай, казани ще рухаються', 'fake_item': 'Це підробка!', 'fake': 'Підробка: надто легка й пахне сажею',
    'hint.next_boss': ' Наступна ціль: %s.', 'hint.guard': 'Ціле на %s%%. ', 'hint.clear': 'Здолай тих, хто лишився.', 'hint.seeking': 'Шукаю місце, зачекай трохи.',
    'hint.relic': 'Ціле на %s%%. ', 'hint.ring': 'Кільце на висоті %s. ', 'hint.rival': ' Суперник пройшов кілець: %s.', 'hint.misses': 'Промахів %s із %s. ',
    # умови
    'rule.no_armor': 'Зніми броню, інакше удар не шкодить', 'rule.fists': 'Лише голими руками', 'rule.racial': 'Шкодить лише магія твоєї раси', 'rule.racial_staff': 'Шкодить лише магія раси або один обраний посох',
    'rule.burning': 'Ти гориш', 'rule.on_foot': 'Лише пішки', 'rule.half_health': 'У тебе половина здоров’я', 'rule.no_fire': 'Сховай вогонь', 'rule.ice': 'Шкодить лише лід',
    'rule.no_shield': 'Без щита', 'rule.melee': 'Лише ближній бій', 'rule.beast_form': 'Спершу стань вовком',
    'fail.k.rule.burning': 'Тебе охопив вогонь', 'fail.k.rule.on_foot': 'Треба було йти пішки', 'fail.k.rule.no_fire': 'У руці був вогонь',
    # провал
    'fail.k.killed': 'Хтось загинув від твоєї руки', 'fail.k.time': 'Час вийшов', 'fail.k.ruined': 'Не вберегли', 'fail.k.melted': 'Розтануло', 'fail.k.relic_lost': 'Річ загублено', 'fail.k.outrun': 'Суперник швидший',
    'fail.k.room': 'Тут замало місця, вийди на рівнину', 'fail.k.villager': 'Загинув житель', 'fail.k.dawn': 'Світає, ніч програно', 'fail.k.dimension': 'Не можна міняти світ', 'fail.k.teleport': 'Не можна телепортуватися', 'fail.k.left': 'Місце лишилося без захисту',
    'fail.k.no_stake': 'Тримай у руці меч: Гострота V, Здобич III, Вогненний аспект II', 'fail.k.soul_lost': 'Не той казан, меч згорів',
    # сходинка спочатку
    'redo.again': 'Починаємо з останнього місця', 'redo.time': 'Час вийшов, ще раз', 'redo.lost': 'Ворог зник, вертається свіжим', 'redo.left': 'Задалеко, починаємо знову', 'redo.rhythm': 'Ритм утрачено, танець спочатку',
    'redo.ruined': 'Не вберегли, ще раз', 'redo.melted': 'Розтануло, ще раз', 'redo.killed': 'Без убивств, ще раз', 'redo.outrun': 'Суперник швидший, ще раз', 'redo.relic_lost': 'Річ загублено, ще раз',
    'redo.rule.burning': 'Тебе охопив вогонь, спочатку', 'redo.rule.on_foot': 'Лише пішки, спочатку', 'redo.warmed': 'Заблизько до вогню, спочатку', 'redo.alarm': 'Тривога! Корону повернули на місце', 'redo.slipped': 'Падіння! Назад на стоянку',
}
RELICS = {  # назва, модель, предмет
    'bell': ('Викрадений дзвін', 'minecraft:item/bell'), 'ice': ('Замерзле серце', 'minecraft:block/blue_ice'), 'crown': ('Корона бастіону', 'minecraft:item/golden_helmet'), 'stone': ('Камінь сестри', 'minecraft:block/mossy_cobblestone'),
}
