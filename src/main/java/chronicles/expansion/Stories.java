package chronicles.expansion;

import java.util.Locale;

final class Stories {
    static String speak(String input, boolean en, boolean day, boolean rain, String objective) {
        String q=input.toLowerCase(Locale.ROOT).replace('ё','е').strip();
        if(q.startsWith("запомни ")||q.startsWith("remember "))
            return en?"I will remember what you told me.":"Запомню твои слова. Спроси потом о своей цели.";
        if(q.startsWith("забудь ")||q.startsWith("forget "))
            return en?"Say ‘forget all’ to clear this conversation.":"Команда «забудь всё» очищает нашу беседу.";
        if(q.contains("печати")||q.contains("печатей")||q.contains("seals"))
            return en?"Keep an empty slot for each earned seal. Check Campaign in the journal.":"Оставь свободное место в рюкзаке для печати. В журнале открой «Кампания». "+objective;
        if(q.contains("помочь")||q.contains("припас")||q.contains("donate"))
            return en?"At an active warehouse hold bread, berries or iron and use /chronicles settlement supply.":"У действующего склада возьми хлеб, ягоды или слиток железа и введи /chronicles settlement supply.";
        if(FactTopic.legend(q)||q.contains("звезд")||q.contains("star"))
            return en?"Legend tells of seven lamps hung above the old road. When the last keeper fell, the sky took over his watch.":
                "По легенде, над старой дорогой горело семь фонарей. Когда последний смотритель уснул навеки, небо взяло его дозор на себя. Так зажглись звёзды.";
        if(q.matches("(?s).*(квест|поручени|куда идти|что (мне )?делать|задани|quest|what next).*"))
            return (en?"Your journal says: ":"В твоём журнале записано: ")+objective;
        if(q.matches("(?s).*(кирк|копать|добыва|pickaxe|mining).*"))
            return en?"Mine stone with a wooden pickaxe. Open Mining on F4 to check your next unlock.":"Начни с деревянной кирки. Добудь камень и проверь ветвь шахтёрства на F4.";
        if(q.matches("(?s).*(професс|навык|кузне|умени|заклин|skill|spell|smith).*"))
            return en?"F4 shows the six paths. Hover over a node to see its cost and prerequisites.":"В древе F4 шесть путей. Наведи курсор на нужный узел, чтобы узнать цену и требования.";
        if(q.matches("(?s).*(спасибо|пока|прощай|bye|thanks).*"))
            return en?"May your lamp burn until dawn.":"Пусть твоя лампа горит до рассвета.";
        if(q.matches("(?s).*(погод|дожд|на улице|weather|rain).*"))
            return rain?(en?"Rain clouds cover the sky.":"Над землёй собрались дождевые тучи."):
                (en?"No rainstorm at the moment.":"Сейчас дождевой бури нет.");
        return (day?(en?"Good day. ":"Доброго дня. "):(en?"Keep a light close. ":"Держи свет под рукой. "))+
            (en?"Ask about local crafts, goods, your quest, or a legend.":"Спроси о местных ремёслах, товарах, задании или старой легенде.");
    }
}
