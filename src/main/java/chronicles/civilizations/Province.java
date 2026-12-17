// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.civilizations;

import java.util.Locale;

/** Revision 1 boundaries and names. Never derive identity from player or load order. */
public record Province(int x,int z,int theme,String name,String story,String trait,String faction){
    public static final int WIDTH=512;
    static final String[][] LORE={
        {"Медяные затоны","Князья Талмы брали плату за каждый мост. Когда река ушла, сборщики остались сторожить сухое русло.","Торг у речных переправ","Братство Мерила"},
        {"Гряда пустых колоколен","Звонари сняли языки колоколов, чтобы скрыть дорогу от сборщиков памяти. В тихие ночи башни всё равно отвечают друг другу.","Дозор древних высот","Безгласные"},
        {"Лес полотняных клятв","Пограничники писали имена беглецов на лентах. Каждый новый узел означал спасённый дом.","Укрытия лесных общин","Ткачи имён"},
        {"Соляной венец","Последняя княгиня Велены заложила корону за соль для зимних кладовых. В долговой книге по сей день пустует строка о возврате.","Пути соляных обозов","Братство Мерила"},
        {"Вересковый рубеж","Архивисты прятали свидетельства о пропавших селениях под вереском. Местные судьи до сих пор клянутся на корнях.","Сельские архивы","Ткачи имён"},
        {"Озёра застывших писем","Скреплённые воском дощечки не дошли до столицы. Рыбаки извлекают их изо льда во время оттепелей.","Зимние стоянки","Безгласные"},
        {"Низина фонарщиков","После исчезновения солнца на один полдень жители стали оставлять у дверей по второму светильнику. Его зажигают для забытых.","Огни на старом тракте","Ткачи имён"},
        {"Пепельный межник","Здесь сгорела первая перепись королевства. На уцелевших межевых столбах выбиты названия городов, которых нет на картах.","Следы старых границ","Братство Мерила"}
    };
    public static Province at(long seed,int px,int pz){
        int x=Math.floorDiv(px,WIDTH),z=Math.floorDiv(pz,WIDTH);
        long v=seed^((long)x*0x9e3779b97f4a7c15L)^((long)z*0xbf58476d1ce4e5b9L);
        v=(v^(v>>>30))*0xbf58476d1ce4e5b9L;v=(v^(v>>>27))*0x94d049bb133111ebL;
        int i=(int)((v^(v>>>31))&7);
        var lore=LORE[i];
        String suffix=(x<0?"З":"В")+Math.abs(x)+(z<0?"С":"Ю")+Math.abs(z);
        return new Province(x,z,i,lore[0]+" · "+suffix,lore[1],lore[2],lore[3]);
    }
    public int west(){return x*WIDTH;}
    public int north(){return z*WIDTH;}
    public String key(){return x+"_"+z;}
    public String bounds(){return "X "+west()+"…"+(west()+511)+"   Z "+north()+"…"+(north()+511);}
}
