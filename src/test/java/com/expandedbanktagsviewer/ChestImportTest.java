package com.expandedbanktagsviewer;

import java.util.ArrayDeque;
import java.util.Queue;
import net.runelite.api.Client;
import net.runelite.api.ScriptEvent;
import net.runelite.api.ScriptEventBuilder;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.JavaScriptCallback;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class ChestImportTest
{
	private Client client;
	private ToggleWidgetController controller;
	private ToggleWidgetController.Listener listener;
	private Widget content;
	private Widget nativeButton;
	private Widget hitbox;
	private ScriptEventBuilder builder;
	private ScriptEvent nativeEvent;
	private Object[] nativeCallback;
	private final Queue<Runnable> callbacks = new ArrayDeque<>();

	@Before
	public void setUp()
	{
		client = mock(Client.class);
		ClientThread thread = mock(ClientThread.class);
		doAnswer(invocation -> { callbacks.add(invocation.getArgument(0)); return null; })
			.when(thread).invokeLater(any(Runnable.class));
		content = mock(Widget.class);
		nativeButton = mock(Widget.class);
		when(content.getChildren()).thenReturn(new Widget[]{null, null, null, nativeButton});
		when(client.getWidget(InterfaceID.Bankmain.ITEMS_CONTAINER)).thenReturn(content);
		when(nativeButton.getParent()).thenReturn(content);
		when(nativeButton.getActions()).thenReturn(new String[]{null, "New tag tab", "Import tag tab"});
		nativeCallback = new Object[]{mock(JavaScriptCallback.class)};
		when(nativeButton.getOnOpListener()).thenReturn(nativeCallback);
		builder = mock(ScriptEventBuilder.class, RETURNS_SELF);
		nativeEvent = mock(ScriptEvent.class);
		when(builder.build()).thenReturn(nativeEvent);
		when(client.createScriptEventBuilder(nativeCallback)).thenReturn(builder);

		Widget root = mock(Widget.class);
		Widget layer = mock(Widget.class);
		hitbox = mock(Widget.class);
		when(client.getWidget(InterfaceID.Bankmain.UNIVERSE)).thenReturn(root);
		when(content.getParent()).thenReturn(root);
		when(root.createChild(anyInt(), anyInt())).thenReturn(layer);
		when(layer.createChild(anyInt(), anyInt()))
			.thenReturn(mock(Widget.class), mock(Widget.class), hitbox);
		listener = mock(ToggleWidgetController.Listener.class);
		controller = new ToggleWidgetController(client, thread);
		controller.maintain(content, true, false, listener);
	}

	@Test
	public void chestExposesImportAndRunsNativeHandlerOnceForMenuAndWidgetCallbacks()
	{
		verify(hitbox).setAction(3, "Import tag tab");
		assertTrue(controller.handleMenuOption("Import tag tab"));
		verify(nativeEvent, never()).run();
		flush();
		verify(client).createScriptEventBuilder(nativeCallback);
		verify(builder).setSource(nativeButton);
		verify(builder).setOp(3);

		ArgumentCaptor<JavaScriptCallback> callback = ArgumentCaptor.forClass(JavaScriptCallback.class);
		verify(hitbox).setOnOpListener(callback.capture());
		ScriptEvent event = mock(ScriptEvent.class);
		when(event.getOp()).thenReturn(4); // Chest action slot 3, rather than native slot 2.
		callback.getValue().run(event);
		verify(nativeEvent, times(1)).run();
		verifyNoInteractions(listener);
	}

	@Test
	public void importUsesTheCurrentButtonAndFindsItsActionIndex()
	{
		Widget replacement = mock(Widget.class);
		when(content.getChildren()).thenReturn(new Widget[]{null, null, null, replacement});
		when(replacement.getActions()).thenReturn(new String[]{null, "New tag tab", null, null, "Import tag tab"});
		when(replacement.getOnOpListener()).thenReturn(nativeCallback);
		controller.handleMenuOption("Import tag tab");
		flush();
		verify(builder).setSource(replacement);
		verify(builder).setOp(5);
		verify(nativeEvent).run();
	}

	@Test
	public void disablingChestCancelsQueuedImport()
	{
		controller.handleMenuOption("Import tag tab");
		controller.updateState(false, false);
		flush();
		verifyNoInteractions(nativeEvent);
	}

	@Test
	public void closingBankCancelsQueuedImport()
	{
		controller.handleMenuOption("Import tag tab");
		when(client.getWidget(InterfaceID.Bankmain.ITEMS_CONTAINER)).thenReturn(null);
		flush();
		verifyNoInteractions(nativeEvent);
	}

	@Test
	public void missingNativeImportDoesNotRunAnotherAction()
	{
		when(nativeButton.getActions()).thenReturn(new String[]{null, "New tag tab", "View tag tabs"});
		controller.handleMenuOption("Import tag tab");
		flush();
		verifyNoInteractions(nativeEvent);
	}

	private void flush()
	{
		while (!callbacks.isEmpty())
		{
			callbacks.remove().run();
		}
	}
}
