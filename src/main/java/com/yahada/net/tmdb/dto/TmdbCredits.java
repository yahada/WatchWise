package com.yahada.net.tmdb.dto;

import java.util.List;

public record TmdbCredits(List<TmdbCreditItem> cast, List<TmdbCreditItem> crew) {
}
