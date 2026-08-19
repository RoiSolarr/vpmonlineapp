package com.example.vpmonline;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import com.cloudinary.Cloudinary;
import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;

import java.util.HashMap;
import java.util.Map;

public class CloudinaryManager {

    private static Cloudinary cloudinary;

    public static void init(Context context) {
        if (cloudinary == null) {
            Map<String, String> config = new HashMap<>();
            config.put("cloud_name", BuildConfig.CLOUDINARY_CLOUD_NAME);
            config.put("api_key", BuildConfig.CLOUDINARY_API_KEY);
            config.put("api_secret", BuildConfig.CLOUDINARY_API_SECRET);

            // Initialize MediaManager with Context
            MediaManager.init(context, config);

            // Optional: keep Cloudinary instance if needed for direct API calls
            cloudinary = new Cloudinary(config);
        }
    }

    public static void uploadImage(Context context, Uri fileUri, UploadCallback callback) {
        init(context);

        MediaManager.get().upload(fileUri)
                .callback(callback)
                .dispatch();
    }


    public static Cloudinary getInstance() {
        if (cloudinary == null) {
            throw new IllegalStateException("CloudinaryManager not initialized. Call init(context) first.");
        }
        return cloudinary;
    }
}
