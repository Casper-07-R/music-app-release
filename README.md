# Koi Releases

Official public release distribution repository for **Koi** (Android APK builds and in-app updater feed).

## Download

- Latest release: [GitHub Releases](https://github.com/Casper-07-R/music-app-release/releases/latest)
- All versions: [Releases Archive](https://github.com/Casper-07-R/music-app-release/releases)

## Repository Structure

```text
.github/workflows/release.yml   # Automated GitHub Release APK publishing on v* tag push
releases/                       # Prebuilt versioned APK packages (Koi-v*.apk)
```

## Automated Updates

The Koi Android application checks the GitHub Releases API for this repository (`Casper-07-R/music-app-release`) and downloads published `.apk` release assets directly.
