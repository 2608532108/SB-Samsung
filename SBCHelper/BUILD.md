# SBC Helper 1.2.1

The standalone app uses BLUETOOTH_CONNECT and offers an optional association scoped to the selected headset. The primary request uses the Android 12L optional codec compatibility API. This build targets SDK 32 and is intended for testing on API 35+ watches. Vendors can reject these requests. Runtime availability of the BluetoothA2dp system methods varies. The CLI class is optional and has no exported Android component. It runs only when started manually from an authorized ADB shell.

1.2.1 adds the persistent 「固定 SBC」 path. Before changing anything it reads the per-device default with BluetoothA2dp.isOptionalCodecsEnabled(device), saves that value in app-private SharedPreferences, then writes setOptionalCodecsEnabled(device, OPTIONAL_CODECS_PREF_DISABLED) and asks the current connection to disable optional codecs. 「恢复默认」 writes the saved default back. No service or boot receiver is added. The hidden methods are called through reflection; because the app still targets SDK 32, AOSP's caller-targetSdk compatibility check allows them with BLUETOOTH_CONNECT alone. A vendor Bluetooth stack may still reject them.

## Build on Linux

Use JDK 17 or later, Android SDK platform 36, build tools 36, zip and OpenSSL. Set BT to the absolute build-tools directory and PLATFORM to the absolute path to android.jar. Run bash build.sh. To reproduce the compiler setup used here, set ECJ to the full path of Eclipse ECJ 3.40.0. The default signing key is temporary and self-signed. A rebuild will require uninstalling the old test app first unless you configured your own KEYSTORE and STOREPASS for both builds.

## Host tests

The tests use model objects. They do not emulate a Bluetooth stack or verify vendor authorization. On a JDK run the following from this directory.

    out=$(mktemp -d)
    javac -d "$out" src/app/watch/codec/{Codec,Session}.java tests/*.java
    java -ea -cp "$out" app.watch.codec.Check

## References

- https://android.googlesource.com/platform/packages/modules/Bluetooth/+/android17-release/android/app/src/com/android/bluetooth/a2dp/A2dpServiceBinder.java
- https://android.googlesource.com/platform/packages/modules/Bluetooth/+/android17-release/framework/java/android/bluetooth/BluetoothA2dp.java
- https://developer.android.com/develop/connectivity/bluetooth/companion-device-pairing


## Round display tests

Run ui-tests/ScreenTest.java as an Android local JVM test using JUnit 4.13.2, Robolectric 4.15.1, compile SDK 36 and Android runtime API 35. The test uses the android-all framework jar for the JVM harness. It writes preview PNG files in the test working directory. Test device names and Bluetooth status are simulated. Tests cover the 432 px and 480 px layouts, larger text, swipe and rotary input, retaining the scroll offset, connection changes, and the path from a button click to a simulated codec report. They do not establish hardware compatibility.

The release APK for app.watch.sbc.round is independently signed. No signing credentials are distributed with the sources. The watch app checks for API level 35 or higher at startup. Earlier watch platforms are not supported.
