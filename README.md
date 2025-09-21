# Ninja Plugin

<!-- Plugin description -->
An IntelliJ Platform plugin that provides Hilt dependency injection assistance for Android development.
Works seamlessly in both IntelliJ IDEA and Android Studio.
<!-- Plugin description end -->

## Features

### Hilt Intention Actions
Quick code assistance for Android Hilt dependency injection:

- **Add `@Inject` Constructor** - Automatically add `@Inject` annotation to constructors
- **Add `@AssistedInject` Constructor** - Add `@AssistedInject` annotation with factory generation
- **Generate Hilt `@Binds` Module** - Create binding modules for interface implementations
- **Generate Hilt `@Provides` Module** - Create provider modules for object instantiation

## Installation

### From JetBrains Marketplace (Recommended)
*Coming soon - plugin will be available in the marketplace*

### Manual Installation
1. Download the latest release from [Releases](../../releases)
2. Open IntelliJ IDEA or Android Studio
3. Go to **File → Settings → Plugins**
4. Click the gear icon and select **Install Plugin from Disk**
5. Select the downloaded `.zip` file
6. Restart your IDE

## Usage

1. Open any Kotlin class in your Android project
2. Place your cursor in a class or method
3. Press **Alt+Enter** (Windows/Linux) or **Opt+Enter** (Mac)
4. Look for "Ninja" category intentions in the popup menu
5. Select the desired Hilt action

## Compatibility

- **IntelliJ IDEA**: 2024.3.1+
- **Android Studio**: Meerkat 2024.3.1+
- **Languages**: Kotlin

## Support

For issues or feature requests, please visit the [GitHub Issues](../../issues) page.