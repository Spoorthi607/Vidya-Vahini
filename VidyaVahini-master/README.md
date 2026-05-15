# Vidya-Vahini Android App

Native Android Studio project for Project 101: a crowdsourced rural student transport tracker.

## Run In Android Studio

1. Open `C:\VidyaVahini` in Android Studio.
2. Let Gradle sync.
3. Open `local.properties`. If Android Studio has not created it yet, copy `local.properties.example` to `local.properties`.
4. Add your Firebase and Google Maps values in `local.properties`. Keep any existing `sdk.dir=...` line.
5. Run the `app` configuration on an emulator or Android phone.

The app works as a polished demo without Firebase keys. Realtime ping sharing starts after Firebase is configured.

## Firebase Connection

1. Go to [Firebase Console](https://console.firebase.google.com/).
2. Create a project, for example `vidya-vahini`.
3. Add an Android app with package name:

```text
com.mindmatrix.vidyavahini
```

4. Enable Authentication, then enable Anonymous sign-in.
5. Create a Realtime Database. Pick the closest region to your users, for example Asia Southeast.
6. In Realtime Database, open Rules and paste `firebase-realtime-database-rules.json`.
7. Open Project settings and copy these values into `local.properties`:

```properties
FIREBASE_API_KEY=...
FIREBASE_APP_ID=...
FIREBASE_PROJECT_ID=...
FIREBASE_DATABASE_URL=...
FIREBASE_STORAGE_BUCKET=...
```

This project initializes Firebase manually, so you do not need `google-services.json`.

## Google Maps Connection

1. Open [Google Cloud Console](https://console.cloud.google.com/).
2. Select the same project you use for Firebase.
3. Enable **Maps SDK for Android**.
4. Create an API key.
5. Restrict the key:
   - Application restriction: Android apps
   - Package name: `com.mindmatrix.vidyavahini`
   - SHA-1: add your debug SHA-1 from Android Studio or Gradle signing report
   - API restriction: Maps SDK for Android
6. Put the key in `local.properties`:

```properties
MAPS_API_KEY=...
```

## Database Shape

When students tap Ping, data is written like this:

```json
{
  "routes": {
    "route_402": {
      "state": {
        "routeId": "route_402",
        "routeName": "Shanti Nagar to Main High School",
        "lastStop": "Market Square",
        "nextStop": "Central Park",
        "busStopIndex": 2,
        "status": "Bus crossed Market Square",
        "lastPingAt": 1710000000000
      },
      "pings": {
        "-pushId": {
          "routeId": "route_402",
          "stopName": "Market Square",
          "createdAt": 1710000000000,
          "createdBy": "firebase-user-id"
        }
      }
    }
  }
}
```
