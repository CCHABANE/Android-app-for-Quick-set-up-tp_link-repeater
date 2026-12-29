# Repeater Control V7

A simple Android app to sign in to a **TP-Link TL-WA850RE V7.0** range extender (and similar TP-Link repeaters that use the same web interface) and change its **Wi-Fi name (SSID)** and **password** directly from your phone.
<table align="center">
  <tr>
    <th align="center">Sign In</th>
    <th align="center">Wireless Settings</th>
  </tr>
  <tr>
    <td align="center">
      <img width="230" height="512" alt="3240" src="https://github.com/user-attachments/assets/6b185813-5a8b-4dbe-85bf-c3cc366897e5" />
    </td>
    <td align="center">
      <img width="230" height="512" alt="3242" src="https://github.com/user-attachments/assets/ad539a10-c195-4401-9c51-62c19c6757b0" />
    </td>
  </tr>
</table>

## How We Built It

This app was built step by step by checking how the repeater's web page talks to the device:

1. **Tested the connection** using Python and `curl` to fix initial IP/DNS issues and see what headers the repeater expects (`Referer` and `Origin`).
2. **Found the login flow** inside the repeater's JavaScript (`su.fun.js`):
   - First, the admin password goes through a simple XOR encoding using a fixed key and dictionary.
   - Then, sending `POST /?code=7&asyn=1` returns a `401` response containing a temporary key and dictionary.
   - The encoded password is encoded a second time with those temporary values to generate a session `id`.
   - Sending `POST /?code=7&asyn=0&id=<encoded_id>` logs in and returns `00000`.
3. **Found the save request** (`POST /?code=1&asyn=0&id=<session_id>`) which sends a plain-text body containing the new Wi-Fi name (`cSsid`) and password (`cPskSecret`).
4. **Built the Android app** in Android Studio using Java and OkHttp with two simple screens:
   - A **Sign In** screen for the repeater IP/URL and admin password.
   - A **Wireless Settings** screen to update the extended Wi-Fi name and password.
5. **Fixed the Gradle version** (matching Android Gradle Plugin with Gradle 9.x) so the project builds cleanly.
6. **Tested on real devices** — it works on other TP-Link repeaters using the same protocol just by changing the IP address.

## How to Use

1. Open the `RepeaterControlV7` folder in **Android Studio**.
2. Wait for **Gradle Sync** to finish, then run the app on your Android phone.
3. Make sure your phone is connected to the repeater's network (and close the repeater's web page in your browser if it is open).
4. In the app, enter:
   - Your repeater's IP address or URL (for example, `http://192.168.100.2` or `http://tplinkrepeater.net`).
   - Your repeater's admin password.
5. Tap **Sign In**.
6. On the next screen, type the new **Extended Network Name (SSID)** and **Wi-Fi Password** (at least 8 characters).
7. Tap **Save Wireless Settings**.

## Requirements

- Android Studio
- An Android phone (Android 6.0 / API 23 or higher)
- A TP-Link repeater on the same local network that uses the classic `code=7` / `code=1` web protocol

## Note

This project was made for personal learning and easier local management of my own repeaters. If you see a `Network error` on the Sign In screen, double-check that the IP address matches your repeater and that your phone is connected to the same network.
