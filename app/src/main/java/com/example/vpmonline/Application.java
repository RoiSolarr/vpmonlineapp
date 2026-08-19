package com.example.vpmonline;

public class Application extends android.app.Application {
    @Override
    public void onCreate() {
        super.onCreate();
        com.google.firebase.FirebaseApp.initializeApp(this);
    }
}
