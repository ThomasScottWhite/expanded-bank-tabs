package com.expandedbanktagsviewer;

import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;

/** The expanded page belongs only to the bank's item view. */
final class BankViewState
{
	private BankViewState()
	{
	}

	static boolean allowsExpandedView(Client client)
	{
		Widget content = client.getWidget(InterfaceID.Bankmain.ITEMS_CONTAINER);
		return content != null && !content.isHidden()
			&& !isVisible(client, InterfaceID.Bankmain.WORNITEMS_CONTAINER)
			&& !isVisible(client, InterfaceID.Bankmain.POTIONSTORE_CONTAINER);
	}

	static boolean allowsChest(Client client)
	{
		Widget content = client.getWidget(InterfaceID.Bankmain.ITEMS_CONTAINER);
		return content != null && !isVisible(client, InterfaceID.Bankmain.WORNITEMS_CONTAINER)
			&& (!content.isHidden() || isPotionStorageOpen(client));
	}

	static boolean isPotionStorageOpen(Client client)
	{
		return isVisible(client, InterfaceID.Bankmain.POTIONSTORE_CONTAINER);
	}

	private static boolean isVisible(Client client, int id)
	{
		Widget widget = client.getWidget(id);
		return widget != null && !widget.isHidden();
	}
}
