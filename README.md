# Expanded Bank Tags Viewer

Expanded Bank Tags Viewer adds an expanded interface to manage and view Bank Tags. It keeps Bank Tags as the source of truth and adds organization tools without replacing the normal bank interface.

## Features

- View all Bank Tags tabs in one scrollable panel.
- Create, rename, delete, collapse, and reorder groups.
- Drag tabs between groups.
- Create new Bank Tags tabs from a group.
- Import tag tabs through the chest's right-click menu.
- Keep tab icons synchronized with Bank Tags.

## Usage

Enable both **Bank Tags** and **Expanded Bank Tags Viewer**, then open a bank and
select the chest button in the bank tab sidebar. Use **Create group** and the
group controls to organize your tabs.

To import a tag tab, copy its export text to your clipboard, right-click the
chest, and select **Import tag tab**. This uses Bank Tags' existing importer,
including its supported formats and error messages.

Left-click a group heading to collapse or expand it; a trailing `+` marks a
collapsed group. Expanded headings have no marker. Rename and Delete remain in
custom groups' right-click menus.
Disable **Left-click collapse/expand groups** in the plugin settings to restore
Rename as the primary action.

Ungrouped bank tabs can also be collapsed, and their collapsed state is saved.
**Hide empty Ungrouped** is enabled by default; disable it in the plugin settings
to keep that section visible when it has no tabs.

Selecting a sidebar tag, the Bank Tags home page, a normal bank tab, equipment,
or potion storage closes the expanded page. The chest stays available in potion
storage; clicking it closes potion storage before opening the expanded page.
The chest is hidden while viewing equipment.

## Compatibility

The plugin stores group settings separately and uses the existing Bank Tags
configuration for tab names, icons, layouts, and item tags.

Bank Tags integration uses the public `BankTagsService`. Sidebar refreshes locate
the existing Bank Tags plugin through `PluginManager`; they do not inject its
private plugin instance or tab manager.

## Development checks

### Windows development client

Double-click **Start Development Client.cmd**, or run `./dev.ps1` from PowerShell.
The launcher builds your current source and starts RuneLite in developer mode
with the plugin loaded. No separate RuneLite installation or custom client JAR
is required. Close the client and launch again after editing Java source.

The launcher uses the JDK in `.local/java/<jdk-folder>` when present, or `JAVA_HOME`
otherwise. On a new machine, install JDK 11 and set `JAVA_HOME` first. The checked-in
Gradle wrapper downloads Gradle automatically.

Development settings, profiles, and game cache are stored under
`.local/runelite-home`, using the `expanded-bank-tabs-dev` profile. Enable **Bank
Tags** and **Expanded Bank Tags Viewer** in RuneLite's plugin settings, then open
a bank to test the chest button.

Run `./dev.ps1 test` for regression tests. In IntelliJ, open this directory as a
Gradle project, select JDK 11 for the Gradle JVM, and run the Gradle `run` task.
Add `-PruneLiteHome=<absolute-path-to>/.local/runelite-home` to that task's arguments
to use the same isolated settings as the Windows launcher.

The `run` task downloads the latest released RuneLite by default, following the
[official example plugin](https://github.com/runelite/example-plugin).
To use a specific release, add `-PruneLiteVersion=<version>`; the existing
`-PruneLiteClientJar=<path-to-client-shaded.jar>` override is also supported.

Run `./dev.ps1 test -PruneLiteVersion=1.13.1` to check against that release,
or `./dev.ps1 test` to use the latest release. The regression tests cover
plugin injection, preserving saved tabs when adding tabs or changing icons, and
sidebar refresh lifecycle handling. JUnit and Mockito are test-only dependencies.

Before release, manually check the chest button, opening a tag, adding a tab,
changing an icon, and reopening the bank in a clean development client with Bank
Tags enabled. Confirm existing tabs, icons, layouts, and groups are preserved.
Also switch from the expanded page to sidebar tags (including layouts), Bank Tags
home, normal bank tabs, equipment, and potion storage. Check that item filtering
and titles match the selected view, that the chest returns in the bank item view,
and that both group-click settings preserve right-click Rename/Delete and dragging.
