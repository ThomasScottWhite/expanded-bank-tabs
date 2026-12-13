package com.expandedbanktagsviewer;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("expandedbanktabs")
public interface ExpandedBankTabsConfig extends Config
{
	@ConfigItem(
		keyName = "enabled",
		name = "Enable Expanded Bank Tags Viewer",
		description = "Show the expanded bank tabs button while a bank is open.",
		position = 1
	)
	default boolean enabled()
	{
		return true;
	}

	@ConfigItem(
		keyName = "collapseGroupsOnClick",
		name = "Left-click collapse/expand groups",
		description = "Collapse or expand groups with left-click. Rename remains in the right-click menu.",
		position = 2
	)
	default boolean collapseGroupsOnClick()
	{
		return true;
	}

	@ConfigItem(
		keyName = "hideEmptyUngrouped",
		name = "Hide empty Ungrouped",
		description = "Hide the Ungrouped bank tabs section when it contains no tabs.",
		position = 3
	)
	default boolean hideEmptyUngrouped()
	{
		return true;
	}

	@ConfigItem(
		keyName = "expandedViewOpen",
		name = "Expanded view open",
		description = "Whether the expanded bank tabs view was open during the previous bank session.",
		hidden = true
	)
	default boolean expandedViewOpen()
	{
		return false;
	}
}
