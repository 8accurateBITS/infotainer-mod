# Infotainer Mod

A customizable Minecraft Fabric Mod for version 26.2 that displays a HUD with real-time information.

## Features

- **Date & Time Display**: Shows current date and time in your HUD
- **Twitch Followers**: Display your Twitch channel's follower count (requires OAuth token)
- **Weather Information**: Shows real-time weather conditions in your current world
- **Fully Customizable**: Configure everything through the Mod Menu
- **Flexible HUD Positioning**: Place the HUD anywhere on your screen

## Installation

1. Install Fabric Loader 0.19.5+ for Minecraft 26.2
2. Install Fabric API 0.161.1+26.2+
3. Optionally install Mod Menu 20.0.5+ for the in-game settings screen
4. Download the Infotainer mod jar and place it in your `mods` folder
5. Launch Minecraft

## Configuration

### Access Settings

Open the Mod Menu in the main menu and click on Infotainer settings.

### Available Settings

- **Show Date/Time**: Toggle date and time display
- **Show Twitch Followers**: Toggle Twitch follower count display
- **Show Weather**: Toggle weather information display
- **Show RSS Feed**: Toggle RSS/Atom feed headlines and set the feed URL
- **HUD X/Y Position and Alignment**: Customize HUD position
- **Twitch Channel**: Enter your Twitch channel name
- **Twitch Client ID**: Enter the Client ID of your Twitch application
- **OAuth Token**: Enter your Twitch OAuth token
- **12/24 Hour Format**: Toggle time format

You can also open the settings in game with the **I** key.

## Twitch Setup

To enable Twitch follower display:

1. Create an application in the [Twitch Developer Console](https://dev.twitch.tv/console/apps) and note its Client ID.
2. Get an OAuth token for that application with the `moderator:read:followers` scope. The token must belong to the channel owner or a moderator of the channel, otherwise Twitch will not return the follower count.
3. Enter your channel name, Client ID and OAuth token in the mod settings.
4. Save and enjoy!

## Configuration File

Settings are saved to `config/infotainer.json`

## Requirements

- Minecraft 26.2
- Fabric Loader 0.19.5+
- Fabric API 0.161.1+26.2+
- Mod Menu 20.0.5+ (optional, for the settings screen)
- Java 25

## Automated builds

Every push to `main` is built automatically with GitHub Actions. The resulting jar is published in the repository's Releases tab. Builds are versioned automatically as `YYYY.MM.DD-<short-sha>`, matching the release tag, so the jar name and the in-game mod version always show which commit they came from.
