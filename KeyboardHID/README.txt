KEYBOARD HID — projet Android

Fonction : téléphone Android compatible en périphérique Bluetooth HID, avec START/STOP.
La boucle envoie Ctrl+V, relâche les touches, Entrée, relâche les touches, puis attend le délai choisi.
Délai minimal : 250 ms. Valeur par défaut : 1000 ms.

IMPORTANT — compatibilité :
- Android 9/API 28 minimum.
- Le constructeur doit autoriser BluetoothHidDevice en mode périphérique.
- Certains modèles/firmwares Xiaomi peuvent ne pas exposer ou autoriser ce profil. Le fait d'avoir Bluetooth ne garantit pas le profil HID périphérique.
- Le PC doit être associé au téléphone dans les paramètres Bluetooth. Le téléphone doit ensuite être sélectionné dans l'application.
- Cette app est un prototype : le profil HID Android peut être désactivé par le firmware et la connexion peut nécessiter un nouvel appairage.

Compilation :
1. Installer Android Studio sur Windows.
2. Ouvrir le dossier KeyboardHID.
3. Laisser Android Studio installer le SDK Android 35 et Gradle.
4. Menu Build > Build Bundle(s) / APK(s) > Build APK(s).
5. L'APK sera généré dans app/build/outputs/apk/debug/app-debug.apk.

L'application est destinée à des tests sur une machine locale que vous contrôlez.
