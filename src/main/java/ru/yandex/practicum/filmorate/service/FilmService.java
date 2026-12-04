package ru.yandex.practicum.filmorate.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.storage.film.FilmStorage;
import ru.yandex.practicum.filmorate.storage.genre.GenreStorage;
import ru.yandex.practicum.filmorate.storage.mpa.MpaStorage;
import ru.yandex.practicum.filmorate.storage.user.UserStorage;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class FilmService {
    private final FilmStorage filmStorage;
    private final UserStorage userStorage;
    private final MpaStorage mpaStorage;
    private final GenreStorage genreStorage;

    public Collection<Film> findAll() {
        return filmStorage.getAll();
    }

    public Film create(Film film) {
        checkMpaAndGenres(film);
        return filmStorage.add(film);
    }

    public Film update(Film film) {
        getById(film.getId());
        checkMpaAndGenres(film);
        return filmStorage.update(film);
    }

    public Film getById(long id) {
        return filmStorage.getById(id).orElseThrow(() -> {
            log.warn("Фильм с id = {} не найден", id);
            return new NotFoundException("Фильм с id = " + id + " не найден");
        });
    }

    public void addLike(long filmId, long userId) {
        getById(filmId);
        checkUserExists(userId);
        filmStorage.addLike(filmId, userId);
        log.info("Пользователь {} поставил лайк фильму {}", userId, filmId);
    }

    public void removeLike(long filmId, long userId) {
        getById(filmId);
        checkUserExists(userId);
        filmStorage.removeLike(filmId, userId);
        log.info("Пользователь {} удалил лайк фильму {}", userId, filmId);
    }

    public List<Film> getPopular(int count) {
        if (count <= 0) {
            log.warn("Некорректное значение count = {}", count);
            throw new ValidationException("Параметр count должен быть больше нуля");
        }
        return filmStorage.getPopular(count);
    }

    private void checkMpaAndGenres(Film film) {
        if (film.getMpa() != null && mpaStorage.getById(film.getMpa().getId()).isEmpty()) {
            log.warn("Рейтинг с id = {} не найден", film.getMpa().getId());
            throw new NotFoundException("Рейтинг с id = " + film.getMpa().getId() + " не найден");
        }
        if (film.getGenres() != null && !film.getGenres().isEmpty()) {
            Set<Integer> genreIds = film.getGenres().stream()
                    .map(Genre::getId)
                    .collect(Collectors.toSet());
            if (genreStorage.getByIds(genreIds).size() < genreIds.size()) {
                log.warn("Не все жанры найдены, переданные id = {}", genreIds);
                throw new NotFoundException("Один или несколько жанров не найдены");
            }
        }
    }

    private void checkUserExists(long userId) {
        if (userStorage.getById(userId).isEmpty()) {
            log.warn("Пользователь с id = {} не найден", userId);
            throw new NotFoundException("Пользователь с id = " + userId + " не найден");
        }
    }
}