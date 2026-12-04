package ru.yandex.practicum.filmorate.storage;

import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.model.Mpa;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.film.FilmDbStorage;
import ru.yandex.practicum.filmorate.storage.genre.GenreDbStorage;
import ru.yandex.practicum.filmorate.storage.mpa.MpaDbStorage;
import ru.yandex.practicum.filmorate.storage.user.UserDbStorage;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@JdbcTest
@AutoConfigureTestDatabase
@Import({FilmDbStorage.class, UserDbStorage.class, MpaDbStorage.class, GenreDbStorage.class})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class FilmDbStorageTest {
    private final FilmDbStorage filmStorage;
    private final UserDbStorage userStorage;
    private final MpaDbStorage mpaStorage;
    private final GenreDbStorage genreStorage;

    private Film newFilm(String name) {
        Film film = new Film();
        film.setName(name);
        film.setDescription("Description");
        film.setReleaseDate(LocalDate.of(2000, 1, 1));
        film.setDuration(100);
        film.setMpa(new Mpa(1, null));
        film.setGenres(new java.util.LinkedHashSet<>(List.of(new Genre(2, null), new Genre(1, null))));
        return filmStorage.add(film);
    }

    private User newUser(String login) {
        User user = new User();
        user.setEmail(login + "@mail.ru");
        user.setLogin(login);
        user.setName(login);
        user.setBirthday(LocalDate.of(1990, 1, 1));
        return userStorage.add(user);
    }

    @Test
    void testAddAndGetById() {
        Film created = newFilm("Film");

        assertThat(filmStorage.getById(created.getId()))
                .isPresent()
                .hasValueSatisfying(film -> {
                    assertThat(film).hasFieldOrPropertyWithValue("id", created.getId());
                    assertThat(film).hasFieldOrPropertyWithValue("name", "Film");
                    assertThat(film).hasFieldOrPropertyWithValue("duration", 100);
                    assertThat(film.getMpa()).isEqualTo(new Mpa(1, "G"));
                    assertThat(film.getGenres()).containsExactly(new Genre(1, "Комедия"), new Genre(2, "Драма"));
                });
    }

    @Test
    void testAddWithoutMpaAndGenres() {
        Film film = new Film();
        film.setName("Plain");
        film.setReleaseDate(LocalDate.of(2000, 1, 1));
        film.setDuration(90);
        Film created = filmStorage.add(film);

        assertThat(filmStorage.getById(created.getId()))
                .isPresent()
                .hasValueSatisfying(f -> {
                    assertThat(f.getMpa()).isNull();
                    assertThat(f.getGenres()).isEmpty();
                });
    }

    @Test
    void testGetByIdUnknown() {
        assertThat(filmStorage.getById(9999)).isEmpty();
    }

    @Test
    void testGetAll() {
        newFilm("A");
        newFilm("B");

        assertThat(filmStorage.getAll()).hasSize(2);
    }

    @Test
    void testUpdate() {
        Film created = newFilm("Old");
        created.setName("New");
        created.setMpa(new Mpa(3, null));
        created.setGenres(Set.of(new Genre(6, null)));
        filmStorage.update(created);

        assertThat(filmStorage.getById(created.getId()))
                .isPresent()
                .hasValueSatisfying(film -> {
                    assertThat(film).hasFieldOrPropertyWithValue("name", "New");
                    assertThat(film.getMpa()).isEqualTo(new Mpa(3, "PG-13"));
                    assertThat(film.getGenres()).containsExactly(new Genre(6, "Боевик"));
                });
    }

    @Test
    void testDelete() {
        Film created = newFilm("ToDelete");
        filmStorage.delete(created.getId());

        assertThat(filmStorage.getById(created.getId())).isEmpty();
    }

    @Test
    void testDeleteUnknown() {
        assertThrows(NotFoundException.class, () -> filmStorage.delete(9999));
    }

    @Test
    void testPopular() {
        Film first = newFilm("First");
        Film second = newFilm("Second");
        Film third = newFilm("Third");
        User u1 = newUser("u1");
        User u2 = newUser("u2");
        filmStorage.addLike(second.getId(), u1.getId());
        filmStorage.addLike(second.getId(), u2.getId());
        filmStorage.addLike(third.getId(), u1.getId());

        assertThat(filmStorage.getPopular(10))
                .extracting(Film::getId)
                .containsExactly(second.getId(), third.getId(), first.getId());
        assertThat(filmStorage.getPopular(1))
                .extracting(Film::getId)
                .containsExactly(second.getId());
    }

    @Test
    void testLikeTwiceCountsOnce() {
        Film first = newFilm("First");
        Film second = newFilm("Second");
        User u1 = newUser("u1");
        User u2 = newUser("u2");
        filmStorage.addLike(first.getId(), u1.getId());
        filmStorage.addLike(first.getId(), u1.getId());
        filmStorage.addLike(second.getId(), u1.getId());
        filmStorage.addLike(second.getId(), u2.getId());

        assertThat(filmStorage.getPopular(10).get(0).getId()).isEqualTo(second.getId());
    }

    @Test
    void testRemoveLike() {
        Film first = newFilm("First");
        Film second = newFilm("Second");
        User user = newUser("user");
        filmStorage.addLike(second.getId(), user.getId());
        filmStorage.removeLike(second.getId(), user.getId());

        assertThat(filmStorage.getPopular(10))
                .extracting(Film::getId)
                .containsExactly(first.getId(), second.getId());
    }

    @Test
    void testMpaStorage() {
        assertThat(mpaStorage.getAll()).hasSize(5);
        assertThat(mpaStorage.getById(1)).contains(new Mpa(1, "G"));
        assertThat(mpaStorage.getById(9999)).isEmpty();
    }

    @Test
    void testGenreStorage() {
        assertThat(genreStorage.getAll()).hasSize(6);
        assertThat(genreStorage.getById(1)).contains(new Genre(1, "Комедия"));
        assertThat(genreStorage.getById(9999)).isEmpty();
        assertThat(genreStorage.getByIds(List.of(2, 1)))
                .containsExactly(new Genre(1, "Комедия"), new Genre(2, "Драма"));
        assertThat(genreStorage.getByIds(List.of(1, 9999))).hasSize(1);
        assertThat(genreStorage.getByIds(List.of())).isEmpty();
    }
}
