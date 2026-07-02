package com.millenium.presidentsim.data.repo;

import android.content.Context;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.millenium.presidentsim.domain.model.Country;
import com.millenium.presidentsim.domain.model.TechNode;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import dagger.hilt.android.qualifiers.ApplicationContext;

@Singleton
public class CountryRepository {

    private final Context ctx;
    private final Gson gson = new Gson();
    private List<Country> countries;
    private List<TechNode> techs;

    @Inject
    public CountryRepository(@ApplicationContext Context ctx) {
        this.ctx = ctx;
    }

    public synchronized List<Country> countries() {
        if (countries == null) countries = loadList("countries.json", new TypeToken<List<Country>>(){}.getType());
        return countries;
    }

    public synchronized List<TechNode> techs() {
        if (techs == null) techs = loadList("techs.json", new TypeToken<List<TechNode>>(){}.getType());
        return techs;
    }

    private <T> T loadList(String fileName, java.lang.reflect.Type type) {
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(ctx.getAssets().open(fileName), StandardCharsets.UTF_8))) {
            return gson.fromJson(r, type);
        } catch (Exception e) {
            throw new RuntimeException("Failed to read asset " + fileName, e);
        }
    }
}
