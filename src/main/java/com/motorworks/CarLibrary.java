package com.motorworks;

import com.motorworks.CarType.Brand;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The showroom: every brand's model line, generation by generation. Each line is a model name, the kind of car it is and
 * the years a new version came out; {@link Design} then draws each one up in its brand's style for that year.
 */
public final class CarLibrary {
    private CarLibrary() {
    }

    private static final Object[][] LINES = {
            // ---------------------------------------------------------------- United States
            {Brand.HALDEN, "Larkspur", "sedan", 1941, 1952, 1961, 1970, 1979, 1988, 1997, 2006, 2014, 2023},
            {Brand.HALDEN, "Meridian", "exec", 1956, 1965, 1974, 1985},
            {Brand.HALDEN, "Sparrow", "small", 1971, 1982, 1993, 2003},
            {Brand.HALDEN, "Prairie", "wagon", 1948, 1958, 1968, 1977, 1987, 1996},
            {Brand.HALDEN, "Homestead", "pickup", 1939, 1949, 1959, 1969, 1981, 1992, 2005, 2017},
            {Brand.HALDEN, "Ridgetop", "suv", 1994, 2002, 2011, 2022},
            {Brand.HALDEN, "Halcyon", "coupe", 1950, 1963, 1973, 1986, 2009},
            {Brand.HALDEN, "Vista X", "sedan", 2035},
            {Brand.IRONSIDE, "Foreman", "pickup", 1937, 1951, 1964, 1975, 1988, 1999, 2010, 2021, 2034},
            {Brand.IRONSIDE, "Drayman", "van", 1962, 1976, 1991, 2007, 2019},
            {Brand.IRONSIDE, "Quarry", "suv", 1972, 1985, 1998, 2009, 2020},
            {Brand.IRONSIDE, "Boxwood", "wagon", 1954, 1966, 1980},
            {Brand.BRANNOCK, "Stampede", "muscle", 1964, 1967, 1970, 1973, 1982, 1993, 2005, 2015, 2024},
            {Brand.BRANNOCK, "Bandolier", "coupe", 1957, 1968, 1971, 1979, 1987},
            {Brand.BRANNOCK, "Corral", "sedan", 1953, 1966, 1978, 1989, 2006},
            {Brand.BRANNOCK, "Thresher", "super", 2003, 2017},
            {Brand.BRANNOCK, "Longhorn", "pickup", 1967, 1984, 2004, 2022},
            {Brand.MARLOWE, "Belvoir", "lux", 1934, 1947, 1955, 1959, 1964, 1972, 1980, 1991, 2001, 2012, 2023},
            {Brand.MARLOWE, "Carlisle", "exec", 1961, 1975, 1986, 1998, 2008},
            {Brand.MARLOWE, "Grandvoyage", "limo", 1938, 1958, 1978, 1995},
            {Brand.MARLOWE, "Promenade", "roadster", 1953, 1962},
            {Brand.MARLOWE, "Summitview", "suv", 1999, 2010, 2021},
            {Brand.TAMARACK, "Trapper", "offroad", 1946, 1956, 1968, 1979, 1990, 2004, 2018},
            {Brand.TAMARACK, "Lodge", "wagon", 1949, 1964, 1978, 1986},
            {Brand.TAMARACK, "Timberline", "suv", 1973, 1984, 1995, 2006, 2016, 2024},
            {Brand.TAMARACK, "Packmule", "pickup", 1963, 1980, 2001},
            {Brand.DUNMORE, "Penny", "small", 1959, 1970, 1981, 1990, 2000, 2011},
            {Brand.DUNMORE, "Clerk", "compact", 1954, 1966, 1976, 1985, 1996, 2007},
            {Brand.DUNMORE, "Carpool", "mpv", 1984, 1997, 2009, 2020},
            {Brand.ROURKE, "Coaster", "hotrod", 1932, 1934, 1940},
            {Brand.ROURKE, "Nightjar", "muscle", 1969, 1978, 1988, 2001, 2013},
            {Brand.ROURKE, "Burnout", "sport", 1996, 2008, 2020},
            {Brand.ROURKE, "Shopwagon", "van", 1955, 1971},
            {Brand.LODESTAR, "Jetline", "sedan", 1950, 1957, 1960, 1967},
            {Brand.LODESTAR, "Orbit", "coupe", 1958, 1963, 1974},
            {Brand.LODESTAR, "Zenith", "exec", 1969, 1977, 1983},
            {Brand.LODESTAR, "Parallax", "super", 1986, 2034},
            {Brand.LODESTAR, "Perihelion", "lux", 2038},
            {Brand.QUILLON, "Basalt", "pickup", 2024, 2033},
            {Brand.QUILLON, "Feldspar", "suv", 2025},
            {Brand.QUILLON, "Obsidian", "super", 2033},
            // ---------------------------------------------------------------- Britain
            {Brand.PEMBERTON, "Kensington", "lux", 1931, 1938, 1951, 1959, 1968, 1980, 1998, 2009, 2022},
            {Brand.PEMBERTON, "Belgravia", "limo", 1936, 1963, 2015},
            {Brand.PEMBERTON, "Ascot", "coupe", 1952, 1966, 1995, 2005, 2018},
            {Brand.PEMBERTON, "Highgrove", "suv", 2016, 2023},
            {Brand.THORNBURY, "Merlin", "sport", 1936, 1952, 1961, 1972, 1994, 2006, 2019},
            {Brand.THORNBURY, "Kite", "roadster", 1949, 1958, 1965, 1975, 1996},
            {Brand.THORNBURY, "Falconer", "sport", 1967, 1983, 1999, 2014},
            {Brand.EASTWICK, "Pip", "micro", 1957, 1964, 1980, 2002, 2020},
            {Brand.EASTWICK, "Hackney", "taxi", 1948, 1958, 1997, 2021},
            {Brand.EASTWICK, "Parson", "compact", 1935, 1953, 1969, 1978},
            {Brand.EASTWICK, "Rambler's Rest", "wagon", 1960, 1974},
            // ---------------------------------------------------------------- Germany
            {Brand.WEISSBERG, "Kanzler", "exec", 1938, 1953, 1960, 1969, 1978, 1987, 1996, 2004, 2015, 2023},
            {Brand.WEISSBERG, "Graf", "lux", 1962, 1972, 1982, 1993, 2005, 2017},
            {Brand.WEISSBERG, "Reisewagen", "wagon", 1976, 1986, 1997, 2012},
            {Brand.WEISSBERG, "Baron", "coupe", 1955, 1971, 1990, 2008},
            {Brand.WEISSBERG, "Gipfel", "suv", 1983, 2000, 2012, 2024},
            {Brand.WEISSBERG, "Silberpfad", "roadster", 1954, 1963, 1989, 2011},
            {Brand.BERGMANN, "Falke", "sedan", 1964, 1975, 1983, 1991, 2000, 2009, 2019},
            {Brand.BERGMANN, "Sturm", "coupe", 1972, 1984, 1995, 2007, 2021},
            {Brand.BERGMANN, "Eber", "suv", 2003, 2014, 2024},
            {Brand.BERGMANN, "Rennwerk R", "super", 1979, 2016},
            {Brand.BERGMANN, "Zugvogel", "wagon", 1988, 1999, 2013},
            {Brand.KLEINHAUS, "Igel", "micro", 1949, 1960, 1971, 2001},
            {Brand.KLEINHAUS, "Mops", "van", 1954, 1967, 1979, 2003, 2023},
            {Brand.KLEINHAUS, "Dachs", "small", 1975, 1984, 1993, 2003, 2013, 2022},
            // ---------------------------------------------------------------- Italy
            {Brand.VANTERA, "Maestrale", "sport", 1955, 1963, 1971},
            {Brand.VANTERA, "Libeccio", "super", 1982, 1995, 2011},
            {Brand.VANTERA, "Zefiro", "roadster", 1969, 1997, 2022},
            {Brand.ORSINO, "Tempesta", "super", 1966, 1973, 1981, 1990, 1999, 2008, 2016, 2023},
            {Brand.ORSINO, "Fulmine", "sport", 1939, 1957, 1964, 1976, 2004},
            {Brand.ORSINO, "Saetta", "super", 1978, 1987, 2004, 2019},
            {Brand.ORSINO, "Domani", "super", 2037},
            {Brand.TESSARO, "Formica", "micro", 1937, 1948, 1957, 1965, 2012, 2021},
            {Brand.TESSARO, "Cicala", "small", 1972, 1983, 1995, 2007},
            {Brand.TESSARO, "Grillo", "coupe", 1968, 1979, 1994},
            {Brand.TESSARO, "Libellula", "roadster", 1959, 1966, 1985},
            {Brand.CASTELLAN, "Duca", "coupe", 1954, 1962, 1970, 1985, 1998, 2010, 2022},
            {Brand.CASTELLAN, "Principe", "exec", 1963, 1984, 1994, 2013},
            {Brand.CASTELLAN, "Arciere", "sport", 1975, 1989, 2002},
            // ---------------------------------------------------------------- France
            {Brand.DELACOUR, "Nuage", "exec", 1934, 1955, 1970, 1989, 2005},
            {Brand.DELACOUR, "Escargot", "micro", 1948, 1961},
            {Brand.DELACOUR, "Papillon", "small", 1974, 1986, 1999, 2010},
            {Brand.DELACOUR, "Girafe", "mpv", 1996, 2006},
            {Brand.DELACOUR, "Avenir", "sedan", 2033},
            {Brand.VALMONT, "Colline", "sedan", 1936, 1950, 1960, 1971, 1982, 1992, 2001},
            {Brand.VALMONT, "Puce", "small", 1962, 1973, 1985, 1998, 2008, 2018},
            {Brand.VALMONT, "Moulin", "van", 1947, 1981, 2014},
            {Brand.VALMONT, "Sommet", "suv", 2011, 2021},
            {Brand.VALMONT, "Fourgon Famille", "mpv", 1985, 1997},
            // ---------------------------------------------------------------- Scandinavia
            {Brand.NORDVIK, "Skald", "sedan", 1958, 1967, 1981},
            {Brand.NORDVIK, "Holm", "exec", 1976, 1990, 1999, 2012},
            {Brand.NORDVIK, "Vidde", "suv", 2002, 2015},
            {Brand.FJELLGARD, "Tyr", "sedan", 1944, 1956, 1966, 1974, 1985, 1994},
            {Brand.FJELLGARD, "Bjorn", "wagon", 1969, 1980, 1991, 2008, 2019},
            {Brand.FJELLGARD, "Elg", "suv", 2003, 2015, 2023},
            {Brand.FJELLGARD, "Rask", "coupe", 1961, 1997},
            // ---------------------------------------------------------------- Japan and Korea
            {Brand.MIZUHARA, "Sora", "compact", 1966, 1974, 1983, 1992, 2001, 2009, 2019},
            {Brand.MIZUHARA, "Kaede", "sedan", 1981, 1990, 1998, 2006, 2014, 2024},
            {Brand.MIZUHARA, "Tsubame", "small", 1973, 1986, 1999, 2015},
            {Brand.MIZUHARA, "Iwao", "offroad", 1960, 1980, 1995, 2010, 2024},
            {Brand.MIZUHARA, "Hako", "mpv", 1990, 2003, 2016},
            {Brand.MIZUHARA, "Taue", "pickup", 1978, 1989, 2005, 2016},
            {Brand.KURODA, "Raijin", "coupe", 1969, 1978, 1989, 1993, 1999, 2008, 2022},
            {Brand.KURODA, "Tora", "sport", 1970, 1984, 1991, 2002, 2020},
            {Brand.KURODA, "Shinobi", "super", 1990, 2016, 2036},
            {Brand.KURODA, "Kumo", "small", 1988, 1996, 2007, 2017},
            {Brand.HAYAKAZE, "Mame", "micro", 1958, 1970, 1993, 2006, 2018},
            {Brand.HAYAKAZE, "Koban", "van", 1968, 1991, 2015},
            {Brand.HAYAKAZE, "Kaze", "roadster", 1991, 2003, 2015},
            {Brand.HAYAKAZE, "Saru", "offroad", 1972, 1987, 1998, 2018},
            {Brand.NAMSAN, "Haneul", "sedan", 1988, 1996, 2004, 2012, 2020},
            {Brand.NAMSAN, "Baram", "small", 1994, 2005, 2017},
            {Brand.NAMSAN, "Baekdu", "suv", 2001, 2010, 2022},
            {Brand.NAMSAN, "Mirae", "suv", 2034},
            // ---------------------------------------------------------------- everywhere else
            {Brand.KESTREL, "Osprey", "suv", 1978, 1992, 2005, 2018},
            {Brand.KESTREL, "Buzzard", "offroad", 1952, 1963, 1996},
            {Brand.KESTREL, "Windhover", "coupe", 1965, 1983},
            {Brand.VOLTA, "Ohm", "micro", 2013, 2024},
            {Brand.VOLTA, "Ampere", "exec", 2012, 2021},
            {Brand.VOLTA, "Joule", "suv", 2016, 2022},
            {Brand.VOLTA, "Coulomb", "sport", 2035},
            {Brand.LUMENAR, "Halo", "sedan", 2017, 2022},
            {Brand.LUMENAR, "Prism", "small", 2023},
            {Brand.LUMENAR, "Aurora", "super", 2025},
            {Brand.LUMENAR, "Glow", "mpv", 2024, 2032},
            {Brand.LUMENAR, "Photon", "coupe", 2036},
            {Brand.ZAVODNY, "Granit", "sedan", 1956, 1967, 1979, 1990},
            {Brand.ZAVODNY, "Zima", "exec", 1950, 1962, 1977},
            {Brand.ZAVODNY, "Taiga", "offroad", 1954, 1972, 1986, 2009},
            {Brand.ZAVODNY, "Vorona", "small", 1968, 1982, 1994},
            {Brand.ZAVODNY, "Bulka", "van", 1958, 1970, 1995},
    };

    private static final Map<String, CarType> CARS = new LinkedHashMap<>();

    /** Adds every showroom car to {@link CarType#values()}. Call once, before registration. */
    public static void load() {
        if (!CARS.isEmpty()) {
            return;
        }
        for (Object[] line : LINES) {
            for (int i = 3; i < line.length; i++) {
                Design d = new Design((Brand) line[0], (String) line[1], (String) line[2], (Integer) line[i]);
                if (CARS.containsKey(d.id)) {
                    throw new IllegalStateException("two cars called " + d.id);
                }
                CARS.put(d.id, CarType.register(new CarType(d)));
            }
        }
    }

    public static List<CarType> cars() {
        return new ArrayList<>(CARS.values());
    }

    /** Car makers with something in the showroom (hand-built models included), in alphabetical order. */
    public static List<Brand> brands() {
        Set<Brand> seen = new HashSet<>();
        for (CarType t : CarType.values()) {
            seen.add(t.brand);
        }
        seen.remove(Brand.NONE);
        List<Brand> out = new ArrayList<>(seen);
        out.sort(java.util.Comparator.comparing(b -> b.display));
        return out;
    }
}
