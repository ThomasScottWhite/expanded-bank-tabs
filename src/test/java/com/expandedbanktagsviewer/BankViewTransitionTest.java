package com.expandedbanktagsviewer;

import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.atomic.AtomicBoolean;
import net.runelite.api.Client;
import net.runelite.api.MenuAction;
import net.runelite.api.ScriptID;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class BankViewTransitionTest
{
	private Client client;
	private ExpandedBankTabsPlugin plugin;
	private ExpandedWidgetSession session;
	private ToggleWidgetController toggle;
	private Widget content;
	private Widget item;
	private AtomicBoolean itemHidden;
	private final Queue<Runnable> callbacks = new ArrayDeque<>();

	@Before
	public void setUp() throws Exception
	{
		client = mock(Client.class);
		content = mock(Widget.class);
		when(client.getWidget(InterfaceID.Bankmain.ITEMS_CONTAINER)).thenReturn(content);
		Widget items = mock(Widget.class);
		item = mock(Widget.class);
		itemHidden = new AtomicBoolean();
		when(item.isHidden()).thenAnswer(invocation -> itemHidden.get());
		doAnswer(invocation -> { itemHidden.set(invocation.getArgument(0)); return null; })
			.when(item).setHidden(anyBoolean());
		when(items.getChildren()).thenReturn(new Widget[]{item});
		when(client.getWidget(InterfaceID.Bankmain.ITEMS)).thenReturn(items);
		session = spy(new ExpandedWidgetSession(client));
		session.hideBankItems();
		assertTrue(itemHidden.get());

		ClientThread thread = mock(ClientThread.class);
		doAnswer(invocation -> { callbacks.add(invocation.getArgument(0)); return null; })
			.when(thread).invokeLater(any(Runnable.class));
		ExpandedBankTabsConfig config = mock(ExpandedBankTabsConfig.class);
		when(config.enabled()).thenReturn(true);
		toggle = mock(ToggleWidgetController.class);
		plugin = new ExpandedBankTabsPlugin();
		set("client", client);
		set("clientThread", thread);
		set("config", config);
		set("configManager", mock(ConfigManager.class));
		set("widgetSession", session);
		set("toggleController", toggle);
		set("scrollbarController", mock(ExpandedScrollbarController.class));
		set("bankTags", mock(BankTagsAdapter.class));
		set("parent", content);
		set("expandedViewVisible", true);
	}

	@Test
	public void bankRebuildHidesNativeItemsBeforeQueuedRefreshRuns()
	{
		for (int id : new int[]{ScriptID.BANKMAIN_INIT, ScriptID.BANKMAIN_FINISHBUILDING,
			ScriptID.BANKMAIN_SIZE_CHECK, ScriptID.BANKMAIN_POPUP_TAB_DRAW})
		{
			// The game's delayed close-storage rebuild unhides a normal bank icon
			// after the expanded page is already visible.
			item.setHidden(false);
			ScriptPostFired event = mock(ScriptPostFired.class);
			when(event.getScriptId()).thenReturn(id);
			plugin.onScriptPostFired(event);
			assertTrue("Items must be hidden in the current frame, script " + id, itemHidden.get());
		}
		verify(session, never()).clearLayerChildren();
		verify(session, never()).disposeLayer();
	}

	@Test
	public void lateBankRebuildDoesNotHideItemsAfterLeavingExpandedPage() throws Exception
	{
		set("expandedViewVisible", false);
		item.setHidden(false);
		ScriptPostFired event = mock(ScriptPostFired.class);
		when(event.getScriptId()).thenReturn(ScriptID.BANKMAIN_FINISHBUILDING);
		plugin.onScriptPostFired(event);
		assertFalse(itemHidden.get());
	}

	@Test
	public void sidebarFilterIsNotOverwrittenByDeferredCleanup()
	{
		plugin.onMenuOptionClicked(menu("View tag tab", 0));
		assertFalse("Restore before Bank Tags filters the bank", itemHidden.get());
		verify(session, never()).clearLayerChildren();
		// The selected tag excludes this item. Deferred cleanup must preserve that.
		item.setHidden(true);
		flush();
		assertTrue(itemHidden.get());
		verify(session).clearLayerChildren();
		verify(session, times(1)).restoreBankItems();
	}

	@Test
	public void nativeBankViewsCloseExpandedPageBeforeTheirAction() throws Exception
	{
		for (int id : new int[]{InterfaceID.Bankmain.POTIONSTORE_BUTTON,
			InterfaceID.Bankmain.WORNITEMS_BUTTON, InterfaceID.Bankmain.MENU_BUTTON})
		{
			set("expandedViewVisible", true);
			session.hideBankItems();
			MenuOptionClicked event = menu("Open", id);
			plugin.onMenuOptionClicked(event);
			assertFalse(itemHidden.get());
			verify(event, never()).consume();
			flush();
		}
	}

	@Test
	public void bankTagsHomeAndNormalTabsAlsoCloseExpandedPage() throws Exception
	{
		for (String option : new String[]{"View tag tabs", "View tab 1", "View all items"})
		{
			set("expandedViewVisible", true);
			session.hideBankItems();
			plugin.onMenuOptionClicked(menu(option, 0));
			assertFalse(itemHidden.get());
			flush();
		}
	}

	@Test
	public void unrelatedActionsKeepExpandedPage()
	{
		plugin.onMenuOptionClicked(menu("Examine", 0));
		assertTrue(itemHidden.get());
		assertTrue(callbacks.isEmpty());
	}

	@Test
	public void nativeViewsKeepTheirVisibilityAndOnlyEquipmentDisablesChest() throws Exception
	{
		for (int id : new int[]{InterfaceID.Bankmain.WORNITEMS_CONTAINER,
			InterfaceID.Bankmain.POTIONSTORE_CONTAINER})
		{
			set("expandedViewVisible", true);
			Widget nativeView = mock(Widget.class);
			when(client.getWidget(id)).thenReturn(nativeView);
			assertFalse(BankViewState.allowsExpandedView(client));
			plugin.onClientTick(new ClientTick());
			verify(toggle, atLeastOnce()).maintain(eq(content),
				eq(id == InterfaceID.Bankmain.POTIONSTORE_CONTAINER), eq(false), any());
			flush();
			verify(session, never()).restoreBankItems();
			when(client.getWidget(id)).thenReturn(null);
		}
		assertTrue(BankViewState.allowsExpandedView(client));
	}

	@Test
	public void potionStorageChestClosesStorageBeforeOpeningExpandedPage() throws Exception
	{
		set("expandedViewVisible", false);
		Widget storage = mock(Widget.class);
		AtomicBoolean storageOpen = new AtomicBoolean(true);
		when(storage.isHidden()).thenAnswer(invocation -> !storageOpen.get());
		when(content.isHidden()).thenAnswer(invocation -> storageOpen.get());
		when(client.getWidget(InterfaceID.Bankmain.POTIONSTORE_CONTAINER)).thenReturn(storage);
		assertTrue(BankViewState.allowsChest(client));
		assertFalse(BankViewState.allowsExpandedView(client));
		plugin.onClientTick(new ClientTick());
		ArgumentCaptor<ToggleWidgetController.Listener> listener =
			ArgumentCaptor.forClass(ToggleWidgetController.Listener.class);
		verify(toggle).maintain(eq(content), eq(true), eq(false), listener.capture());
		doAnswer(invocation -> { storageOpen.set(false); return null; })
			.when(client).menuAction(-1, InterfaceID.Bankmain.POTIONSTORE_BUTTON,
				MenuAction.CC_OP, 1, -1, "Potion store", "");
		listener.getValue().toggleExpandedView();
		verify(client).menuAction(-1, InterfaceID.Bankmain.POTIONSTORE_BUTTON,
			MenuAction.CC_OP, 1, -1, "Potion store", "");
		assertFalse(isExpanded());
		flush();
		assertTrue(isExpanded());
		assertFalse(storageOpen.get());
	}

	@Test
	public void chestDoesNotRenderExpandedPageIfPotionStorageHasNotClosed() throws Exception
	{
		set("expandedViewVisible", false);
		when(client.getWidget(InterfaceID.Bankmain.POTIONSTORE_CONTAINER)).thenReturn(mock(Widget.class));
		plugin.onClientTick(new ClientTick());
		ArgumentCaptor<ToggleWidgetController.Listener> listener =
			ArgumentCaptor.forClass(ToggleWidgetController.Listener.class);
		verify(toggle).maintain(eq(content), eq(true), eq(false), listener.capture());
		listener.getValue().toggleExpandedView();
		flush();
		assertFalse(isExpanded());
		verify(session, never()).ensureLayer(any(), any(), anyBoolean(), anyBoolean(), any());
	}

	private boolean isExpanded() throws Exception
	{
		Field field = ExpandedBankTabsPlugin.class.getDeclaredField("expandedViewVisible");
		field.setAccessible(true);
		return field.getBoolean(plugin);
	}

	@Test
	public void activeSidebarTagClosesExpandedPageWithoutRestoringOldFilter() throws Exception
	{
		BankTagsAdapter tags = mock(BankTagsAdapter.class);
		when(tags.getActiveTag()).thenReturn("slayer");
		set("bankTags", tags);
		plugin.onClientTick(new ClientTick());
		flush();
		verify(session).forgetBankItems();
		verify(session, never()).restoreBankItems();
	}

	@Test
	public void expandedTileKeepsItsOwnCallbackAlive() throws Exception
	{
		Widget tile = mock(Widget.class);
		Field field = ExpandedBankTabsPlugin.class.getDeclaredField("widgetRegistry");
		field.setAccessible(true);
		((ExpandedWidgetRegistry) field.get(plugin)).registerTab(tile, "slayer");
		MenuOptionClicked event = menu("View tag tab", 0);
		when(event.getWidget()).thenReturn(tile);
		plugin.onMenuOptionClicked(event);
		assertTrue(itemHidden.get());
		assertTrue(callbacks.isEmpty());
		verify(session, never()).hideLayer();
	}

	@Test
	public void deferredCleanupDoesNotDeleteAReopenedExpandedPage() throws Exception
	{
		plugin.onMenuOptionClicked(menu("View tag tab", 0));
		set("expandedViewVisible", true);
		flush();
		verify(session, never()).clearLayerChildren();
	}

	@Test
	public void disabledChestIgnoresQueuedActions()
	{
		ClientThread thread = mock(ClientThread.class);
		doAnswer(invocation -> { callbacks.add(invocation.getArgument(0)); return null; })
			.when(thread).invokeLater(any(Runnable.class));
		ToggleWidgetController controller = new ToggleWidgetController(client, thread);
		ToggleWidgetController.Listener listener = mock(ToggleWidgetController.Listener.class);
		controller.maintain(null, true, false, listener);
		controller.handleMenuOption(ToggleWidgetController.TOGGLE_OPTION);
		controller.handleMenuOption(ToggleWidgetController.NEW_TAB_OPTION);
		controller.updateState(false, false);
		flush();
		verifyNoInteractions(listener);
	}

	@Test
	public void closedOrHiddenBankDoesNotAllowExpandedPage()
	{
		when(content.isHidden()).thenReturn(true);
		assertFalse(BankViewState.allowsExpandedView(client));
		when(client.getWidget(InterfaceID.Bankmain.ITEMS_CONTAINER)).thenReturn(null);
		assertFalse(BankViewState.allowsExpandedView(client));
	}

	private MenuOptionClicked menu(String option, int component)
	{
		MenuOptionClicked event = mock(MenuOptionClicked.class);
		when(event.getMenuOption()).thenReturn(option);
		when(event.getParam1()).thenReturn(component);
		return event;
	}

	private void flush()
	{
		while (!callbacks.isEmpty())
		{
			callbacks.remove().run();
		}
	}

	private void set(String name, Object value) throws Exception
	{
		Field field = ExpandedBankTabsPlugin.class.getDeclaredField(name);
		field.setAccessible(true);
		field.set(plugin, value);
	}
}
