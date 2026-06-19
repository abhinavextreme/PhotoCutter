# Publishing Guide

This guide covers publishing **PhotoCutter** (`:photoeditor`) to **Maven Central** and **JitPack**.

## Prerequisites

- GitHub (or GitLab) repository with tagged releases
- [Sonatype Central Portal](https://central.sonatype.com/) account (for Maven Central)
- GPG key for signing artifacts

## Maven Central

### 1. Configure signing and credentials

Add to `~/.gradle/gradle.properties` (never commit secrets):

```properties
signing.keyId=YOUR_KEY_ID
signing.password=YOUR_KEY_PASSWORD
signing.secretKeyRingFile=/path/to/secring.gpg

mavenCentralUsername=YOUR_SONATYPE_TOKEN_USER
mavenCentralPassword=YOUR_SONATYPE_TOKEN_PASSWORD
```

### 2. Update coordinates

Edit `gradle.properties` in the project root:

```properties
PHOTOCUTTER_MAVEN_GROUP=com.photocutter
PHOTOCUTTER_MAVEN_ARTIFACT=photoeditor
PHOTOCUTTER_MAVEN_VERSION=1.0.0
```

Update `pom` metadata in `photoeditor/build.gradle.kts` (URL, SCM, developer ID).

### 3. Publish

```bash
./gradlew :photoeditor:publishToMavenCentral
./gradlew :photoeditor:publishAndReleaseToMavenCentral  # after portal approval
```

### 4. Generate Dokka documentation

```bash
./gradlew :photoeditor:dokkaHtml
# Output: photoeditor/build/dokka/html/
```

## JitPack

### 1. Push to GitHub

Ensure the repository is public and includes the library module.

### 2. Create a release tag

```bash
git tag v1.0.0
git push origin v1.0.0
```

### 3. Add JitPack repository

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}
```

### 4. Consume

```kotlin
dependencies {
    implementation("com.github.YOUR_GITHUB_USER.PhotoCutter:photoeditor:1.0.0")
}
```

JitPack builds from the `:photoeditor` module automatically when configured. Add a `jitpack.yml` if you need a custom JDK:

```yaml
jdk:
  - openjdk17
before_install:
  - sdk install java 17.0.12-tem
  - sdk use java 17.0.12-tem
```

## Local Maven (for testing)

```bash
./gradlew :photoeditor:publishToMavenLocal
```

```kotlin
dependencies {
    implementation("com.photocutter:photoeditor:1.0.0")
}
```

Ensure `mavenLocal()` is in your `repositories` block.

## Integration Checklist for Host Apps

1. Add dependency (project, Maven Central, or JitPack)
2. Host app must use `minSdk 30+`
3. No extra permissions required for Photo Picker
4. FileProvider is merged automatically via library manifest (`${applicationId}.photocutter.fileprovider`)
5. ProGuard: consumer rules are bundled in `consumer-rules.pro`

## Versioning

Follow [Semantic Versioning](https://semver.org/):

- **MAJOR** — breaking API changes
- **MINOR** — new features, backward compatible
- **PATCH** — bug fixes

Update `PHOTOCUTTER_MAVEN_VERSION` and create a Git tag for each release.
