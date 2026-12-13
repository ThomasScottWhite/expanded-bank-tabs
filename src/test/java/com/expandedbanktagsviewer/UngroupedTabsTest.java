package com.expandedbanktagsviewer;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class UngroupedTabsTest
{
	private BankTabGroupManager groups;
	private ExpandedViewModelFactory factory;
	private boolean hideEmpty = true;
	private final List<BankTab> tabs = new ArrayList<>();
	private final AtomicReference<String> saved = new AtomicReference<>();

	@Before
	public void setUp()
	{
		ConfigManager config = mock(ConfigManager.class);
		when(config.getConfiguration("expandedbanktabs", "groups")).thenAnswer(invocation -> saved.get());
		doAnswer(invocation -> { saved.set(invocation.getArgument(2)); return null; })
			.when(config).setConfiguration(eq("expandedbanktabs"), eq("groups"), anyString());
		groups = new BankTabGroupManager(config, new Gson());
		BankTagsAdapter bankTags = mock(BankTagsAdapter.class);
		when(bankTags.loadTabs()).thenAnswer(invocation -> new ArrayList<>(tabs));
		factory = new ExpandedViewModelFactory(bankTags, groups, new ExpandedBankTabsConfig()
		{
			@Override
			public boolean hideEmptyUngrouped()
			{
				return hideEmpty;
			}
		});
	}

	@Test
	public void emptyUngroupedIsHiddenByDefaultAndCanBeShown()
	{
		assertTrue(new ExpandedBankTabsConfig() { }.hideEmptyUngrouped());
		assertTrue(factory.create().isEmpty());
		hideEmpty = false;
		assertEquals(1, factory.create().size());
		assertNull(factory.create().get(0).getId());
		assertTrue(factory.create().get(0).getTabs().isEmpty());
	}

	@Test
	public void assigningLastTabHidesUngroupedWithoutChangingGroupOrder()
	{
		tabs.add(new BankTab("slayer", 4151));
		BankTabGroup custom = groups.create("Gear");
		assertEquals(2, factory.create().size());
		groups.assign("slayer", custom.getId());
		assertEquals(1, factory.create().size());
		assertEquals(custom.getId(), factory.create().get(0).getId());
		groups.assign("slayer", null);
		List<ExpandedViewGroup> visible = factory.create();
		assertEquals(2, visible.size());
		assertEquals(custom.getId(), visible.get(0).getId());
		assertNull(visible.get(1).getId());
		assertEquals("slayer", visible.get(1).getTabs().get(0).getTag());
	}

	@Test
	public void ungroupedCollapseSurvivesReloadAndBeingTemporarilyEmpty()
	{
		tabs.add(new BankTab("slayer", 4151));
		groups.toggleCollapsed(null);
		groups.reload();
		assertTrue(groups.isUngroupedCollapsed());
		assertTrue(factory.create().get(0).isCollapsed());
		tabs.clear();
		assertTrue(factory.create().isEmpty());
		tabs.add(new BankTab("raids", 4151));
		assertTrue(factory.create().get(0).isCollapsed());
		groups.toggleCollapsed(null);
		groups.reload();
		assertFalse(factory.create().get(0).isCollapsed());
	}

	@Test
	public void existingSavedGroupsDefaultToExpandedUngrouped()
	{
		saved.set("{\"version\":3,\"groups\":[{\"id\":\"gear\",\"name\":\"Gear\","
			+ "\"tabs\":[\"slayer\"],\"collapsed\":true}],\"ungroupedIndex\":0,\"ungroupedTabs\":[\"raids\"]}");
		groups.reload();
		assertFalse(groups.isUngroupedCollapsed());
		assertTrue(groups.find("gear").isCollapsed());
		groups.toggleCollapsed(null);
		groups.reload();
		assertTrue(groups.isUngroupedCollapsed());
		assertEquals(0, groups.getUngroupedIndex());
		assertEquals("slayer", groups.find("gear").getTabs().get(0));
		assertTrue(groups.find("gear").isCollapsed());
	}

	@Test
	public void ungroupedCollapseActionPersistsAndQueuesRebuild()
	{
		ClientThread thread = mock(ClientThread.class);
		ExpandedBankTabActions.Host host = mock(ExpandedBankTabActions.Host.class);
		ExpandedBankTabActions actions = new ExpandedBankTabActions(null, thread, null, groups, null, null, null);
		actions.handleGroupOperation(ExpandedViewRenderer.GROUP_MENU_COLLAPSE, null, host);
		assertTrue(groups.isUngroupedCollapsed());
		ArgumentCaptor<Runnable> rebuild = ArgumentCaptor.forClass(Runnable.class);
		verify(thread).invokeLater(rebuild.capture());
		rebuild.getValue().run();
		verify(host).rebuildExpandedView();
		groups.reload();
		assertTrue(groups.isUngroupedCollapsed());
	}
}
