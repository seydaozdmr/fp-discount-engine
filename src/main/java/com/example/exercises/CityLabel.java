package com.example.exercises;

import com.example.fpcore.Option;

public class CityLabel {

    static final String UNKNOWN = "Bilinmiyor";

    // Eski (legacy) modeli taklit ediyor: alanlar null olabilir.
    // Alanlara doğrudan dokunma; dışarıya yalnız Option döndüren getter'lar açılır.

    public record City(String nameOrNull) {
        // (1) name(): isim null olabilir → Option<String>
        public Option<String> name() {
            return Option.ofNullable(nameOrNull);
        }
    }

    public record Address(String street, City cityOrNull) {
        // (1) city(): şehir null olabilir → Option<City>
        public Option<City> city() {
            return Option.ofNullable(cityOrNull);
        }
    }

    public record User(String username, Address addressOrNull) {
        // (1) address(): adres null olabilir → Option<Address>
        public Option<Address> address() {
            return Option.ofNullable(addressOrNull);
        }
    }

    // (2) Zincir: user → address → city → name; herhangi bir halka boşsa "Bilinmiyor".
    //     if ve null kontrolü yok; yalnız flatMap / map / getOrElse.
    // (3) Bonus: şehir adı boş ya da yalnız boşluksa da "Bilinmiyor" (filter).
    public static String cityLabel(Option<User> user) {
        return user.flatMap(User::address).flatMap(Address::city).flatMap(City::name).filter(s->!s.isBlank()).getOrElse(UNKNOWN);
    }
}
