package com.bombcat.engine;

import java.util.*;

public record CatIdentity(String name, CatLook look) {
    public CatIdentity { Objects.requireNonNull(name); Objects.requireNonNull(look); }
    public static List<CatIdentity> cast(int count, long seed, CatLook human) {
        if(count<2 || count>5) throw new IllegalArgumentException("Choose 2–5 cats");
        var random=new Random(seed ^ 0xCA7C05L);
        var names=new ArrayList<>(List.of("Mochi","Beans","Pixel","Luna","Miso","Biscuit","Tofu","Noodle","Pepper","Pickle"));
        Collections.shuffle(names,random);
        var cast=new ArrayList<CatIdentity>();cast.add(new CatIdentity("You",human));
        var looks=new HashSet<CatLook>();looks.add(human);
        for(int i=1;i<count;i++) {
            CatLook look;
            do {look=CatLook.random(random);}while(!looks.add(look));
            cast.add(new CatIdentity(names.get(i-1),look));
        }
        return List.copyOf(cast);
    }
}
