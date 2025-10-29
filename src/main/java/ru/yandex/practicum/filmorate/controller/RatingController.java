package ru.yandex.practicum.filmorate.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.filmorate.model.rating.Rating;
import ru.yandex.practicum.filmorate.storage.RatingDbStorage;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mpa")
public class RatingController {

    private final RatingDbStorage ratingDbStorage;

    @GetMapping
    public List<Rating> getAll() {
        return ratingDbStorage.findAll();
    }

    @GetMapping("/{id}")
    public Rating getById(@PathVariable int id) {
        return ratingDbStorage.findById(id);
    }
}
