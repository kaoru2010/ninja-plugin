# Ninja Plugin

<!-- Plugin description -->
An IntelliJ Platform plugin that works in both IntelliJ IDEA and Android Studio.
This plugin provides cross-platform compatibility and demonstrates basic plugin functionality.
<!-- Plugin description end -->

An IntelliJ Platform plugin that works in both IntelliJ IDEA and Android Studio.

## Compatibility

- **IntelliJ IDEA**: 2024.3.1+
- **Android Studio**: Meerkat 2024.3.1+ (build 243.22562.218)
- **Platform**: IntelliJ Platform 2024.3.1

## Features

- Cross-platform compatibility (IntelliJ IDEA & Android Studio)
- Sample action in Tools menu demonstrating basic plugin functionality

## Development

### Prerequisites

- JDK 21 or higher
- Gradle (included via wrapper)

### Building

```bash
# Build the plugin
./gradlew buildPlugin

# Run plugin in development IDE
./gradlew runIde

# Run tests
./gradlew test
```

### Project Structure

```
src/main/
├── kotlin/com/example/ninja/
│   └── NinjaAction.kt          # Sample action implementation
└── resources/META-INF/
    ├── plugin.xml              # Main plugin configuration
    └── android-studio.xml      # Android Studio specific configuration
```

### Configuration Files

- `gradle.properties`: Contains plugin metadata and platform configuration
- `build.gradle.kts`: Gradle build configuration using IntelliJ Platform Gradle Plugin 2.x
- `plugin.xml`: Main plugin descriptor with cross-platform compatibility settings

### Android Studio Compatibility

The plugin uses optional dependencies for Android Studio features:

```xml
<depends optional="true" config-file="android-studio.xml">org.jetbrains.android</depends>
```

This ensures the plugin works in both IntelliJ IDEA (without Android support) and Android Studio (with Android support).

## Installation

1. Build the plugin using `./gradlew buildPlugin`
2. Install the generated `.zip` file from `build/distributions/` in your IDE
3. Restart the IDE
4. Find "Ninja Action" in the Tools menu

## License

[Add your license here]