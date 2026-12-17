// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.expansion;

import java.util.Locale;

enum FactTopic {
    NONE, STOCK, NAME, CENSUS, STORES, BUILDINGS, ROUTES, RECORD;
    static boolean legend(String text){
        return text.toLowerCase(Locale.ROOT).matches("(?s).*\\b(расскажи|поведай|придумай|сочини|tell|invent)\\b.*\\b(легенд[уые]|предание|сказку|legend|folktale)\\b.*");
    }
    static FactTopic classify(String input) {
        String q=input.toLowerCase(Locale.ROOT).replace('ё','е').replaceAll("\\s+"," ").strip();
        if(q.startsWith("запомни ")||q.startsWith("remember ")||q.startsWith("забудь ")||q.startsWith("forget "))return NONE;
        if(q.matches(".*(торгуешь|как торговать|хочу купить|продаешь|товар|ассортимент|что прода|обменять|сколько стоит|цены|your (stock|goods|wares)|you sell|for sale|your trades?).*"))return STOCK;
        if(q.matches(".*(дорог[аиуе]|дорогах|караван|маршрут|рейс|торговых связ|\\b(roads?|routes?|caravans?)\\b).*"))return ROUTES;
        if(q.matches(".*(населени|сколько (здесь |у вас )?(жител|людей)|ремесл|профессии|перепис|population|how many (people|villagers)|crafts|occupations).*"))return CENSUS;
        if(q.matches(".*(запас|казн[аеыу]|ресурс|сколько (еды|пищи|материалов)|treasury|supplies|food stocks|resources).*"))return STORES;
        if(q.matches(".*(постройк|здани[яей]|построено|мастерск|стройк|buildings?|workshops?|construction).*"))return BUILDINGS;
        if(q.matches(".*(как (называется|зовется)|название|где мы|where are we|name of (this|the|your)|village name|town name).*"))return NAME;
        if(q.matches(".*(новости|событи|произошло|news|events|поселени|деревн|летопис|союзник|сосед|ваш город|наш город|village|settlement|chronicle|neighbou?r|allies|your town).*"))return RECORD;
        return NONE;
    }
}
