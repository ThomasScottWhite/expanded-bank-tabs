package com.expandedbanktagsviewer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.runelite.api.ScriptEvent;
import net.runelite.api.widgets.JavaScriptCallback;
import net.runelite.api.widgets.Widget;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class GroupHeaderInteractionTest
{
	@Test
	public void leftClickCollapsesAndRightClickStillRenames()
	{
		checkHeader(true, false);
	}

	@Test
	public void collapsedHeaderExpandsAndShowsItsState()
	{
		checkHeader(true, true);
	}

	@Test
	public void legacySettingKeepsRenameAsPrimaryAction()
	{
		checkHeader(false, false);
	}

	@Test
	public void ungroupedHeaderCollapsesWithoutRenameOrDelete()
	{
		checkHeader(false, false, null);
	}

	@Test
	public void collapsedUngroupedHeaderHasTrailingPlusAndCanExpand()
	{
		checkHeader(true, true, null);
	}

	@Test
	public void collapseOnClickIsEnabledByDefault()
	{
		assertTrue(new ExpandedBankTabsConfig() { }.collapseGroupsOnClick());
	}

	private void checkHeader(boolean collapseOnClick, boolean collapsed)
	{
		checkHeader(collapseOnClick, collapsed, "gear");
	}

	private void checkHeader(boolean collapseOnClick, boolean collapsed, String groupId)
	{
		ExpandedBankTabsConfig config = mock(ExpandedBankTabsConfig.class);
		when(config.collapseGroupsOnClick()).thenReturn(collapseOnClick);
		Widget layer = mock(Widget.class);
		Widget content = mock(Widget.class);
		when(content.getWidth()).thenReturn(500);
		when(content.getHeight()).thenReturn(400);
		List<Widget> children = new ArrayList<>();
		when(layer.createChild(anyInt(), anyInt())).thenAnswer(invocation ->
		{
			Widget child = mock(Widget.class);
			children.add(child);
			return child;
		});
		ExpandedViewRenderer.Listener listener = mock(ExpandedViewRenderer.Listener.class);
		new ExpandedViewRenderer(mock(BankTagsAdapter.class), config).render(layer, content,
			Collections.singletonList(new ExpandedViewGroup("Gear", groupId, Collections.emptyList(), collapsed)),
			new ExpandedWidgetRegistry(), listener);
		Widget header = children.get(1);
		verify(header).setText("Gear" + (collapsed ? " +" : ""));
		if (groupId == null)
		{
			verify(header).setAction(1, collapsed ? "Expand bank tab group" : "Collapse bank tab group");
			verify(header, never()).setAction(anyInt(), eq("Rename bank tab group"));
			verify(header, never()).setAction(anyInt(), eq("Delete bank tab group"));
			ArgumentCaptor<JavaScriptCallback> callback = ArgumentCaptor.forClass(JavaScriptCallback.class);
			verify(header).setOnOpListener(callback.capture());
			ScriptEvent event = mock(ScriptEvent.class);
			when(event.getOp()).thenReturn(2);
			callback.getValue().run(event);
			verify(listener).onGroupOperation(event, ExpandedViewRenderer.GROUP_MENU_COLLAPSE);
			return;
		}
		verify(header).setAction(collapseOnClick ? 1 : 3,
			collapsed ? "Expand bank tab group" : "Collapse bank tab group");
		verify(header).setAction(collapseOnClick ? 3 : 1, "Rename bank tab group");
		verify(header).setAction(2, "Delete bank tab group");

		ArgumentCaptor<JavaScriptCallback> callback = ArgumentCaptor.forClass(JavaScriptCallback.class);
		verify(header).setOnOpListener(callback.capture());
		// Flipping the setting must not change callbacks on already-rendered menus.
		when(config.collapseGroupsOnClick()).thenReturn(!collapseOnClick);
		ScriptEvent event = mock(ScriptEvent.class);
		when(event.getOp()).thenReturn(2);
		callback.getValue().run(event);
		verify(listener).onGroupOperation(event, collapseOnClick
			? ExpandedViewRenderer.GROUP_MENU_COLLAPSE : ExpandedViewRenderer.GROUP_MENU_RENAME);
		when(event.getOp()).thenReturn(4);
		callback.getValue().run(event);
		verify(listener).onGroupOperation(event, collapseOnClick
			? ExpandedViewRenderer.GROUP_MENU_RENAME : ExpandedViewRenderer.GROUP_MENU_COLLAPSE);
	}
}
