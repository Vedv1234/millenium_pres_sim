package com.millenium.presidentsim.di;

import android.content.Context;

import androidx.room.Room;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.millenium.presidentsim.data.local.AppDatabase;
import com.millenium.presidentsim.data.local.SaveDao;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;

@Module
@InstallIn(SingletonComponent.class)
public class AppModule {

    @Provides
    @Singleton
    public AppDatabase provideDb(@ApplicationContext Context ctx) {
        return Room.databaseBuilder(ctx, AppDatabase.class, "presidentsim.db").build();
    }

    @Provides
    public SaveDao provideSaveDao(AppDatabase db) {
        return db.saveDao();
    }

    @Provides
    @Singleton
    public FirebaseAuth provideAuth() {
        return FirebaseAuth.getInstance();
    }

    @Provides
    @Singleton
    public FirebaseFirestore provideFirestore() {
        return FirebaseFirestore.getInstance();
    }
}
