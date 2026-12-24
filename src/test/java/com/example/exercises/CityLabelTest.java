package com.example.exercises;

import com.example.exercises.CityLabel.Address;
import com.example.exercises.CityLabel.City;
import com.example.exercises.CityLabel.User;
import com.example.fpcore.Option;
import org.junit.jupiter.api.Test;

import static com.example.exercises.CityLabel.cityLabel;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CityLabelTest {

    @Test
    void addressAndCityPresent() {
        User user = new User("ayse", new Address("Kordon", new City("İzmir")));
        assertEquals("İzmir", cityLabel(Option.some(user)));
    }

    @Test
    void addressMissing() {
        User user = new User("ayse", null);
        assertEquals("Bilinmiyor", cityLabel(Option.some(user)));
    }

    @Test
    void cityMissing() {
        User user = new User("ayse", new Address("Kordon", null));
        assertEquals("Bilinmiyor", cityLabel(Option.some(user)));
    }

    @Test
    void cityNameMissing() {
        User user = new User("ayse", new Address("Kordon", new City(null)));
        assertEquals("Bilinmiyor", cityLabel(Option.some(user)));
    }

    @Test
    void userNone() {
        assertEquals("Bilinmiyor", cityLabel(Option.none()));
    }

    @Test
    void gettersWrapNullsInsteadOfReturningNull() {
        assertTrue(new User("ayse", null).address().isEmpty());
        assertTrue(new Address("Kordon", null).city().isEmpty());
        assertTrue(new City("İzmir").name().isDefined());
    }

    @Test
    void blankCityNameIsUnknown() {
        User user = new User("ayse", new Address("Kordon", new City("   ")));
        assertEquals("Bilinmiyor", cityLabel(Option.some(user)));
    }
}
