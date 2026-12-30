সুজানার শেখার দুনিয়া — Android ও Web App

ওয়েব অ্যাপ:
- web-app/index.html ফাইলটি Chrome-এ খুলে চালানো যায়।
- PWA Install/অফলাইন সুবিধার জন্য web-app ফোল্ডারটি HTTPS ওয়েব হোস্টিংয়ে প্রকাশ করুন।
- এরপর Android Chrome-এ সাইট খুলে menu > Install app / Add to Home screen নির্বাচন করুন।
- সরাসরি file:// থেকে খোলা হলে PWA install ও service worker অফলাইন ক্যাশ কাজ করবে না।

Android APK:
1. কম্পিউটারে Android Studio এবং JDK 17 ইনস্টল করুন।
2. android-project ফোল্ডারটি Android Studio-তে Open করুন।
3. Gradle Sync সম্পন্ন হতে দিন।
4. Build > Build Bundle(s) / APK(s) > Build APK(s) নির্বাচন করুন।
5. APK: app/build/outputs/apk/debug/app-debug.apk

গুরুত্বপূর্ণ:
- এই প্যাকেজে APK-র সোর্স প্রজেক্ট আছে; এখানে APK binary compile করা হয়নি।
- বাংলা/ইংরেজি উচ্চারণ ফোনের Text-to-Speech voice engine ও ইনস্টল করা voice data-এর ওপর নির্ভরশীল।
- তারকা ও শেখার কাউন্ট একই ডিভাইস/ব্রাউজারে local storage-এ থাকে।
- অ্যাপটি শিশুদের জন্য অফলাইন শেখার কনটেন্ট; বিজ্ঞাপন, লগইন বা বাহ্যিক ট্র্যাকিং নেই।
