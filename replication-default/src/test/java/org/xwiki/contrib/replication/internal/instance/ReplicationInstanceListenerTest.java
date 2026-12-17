/*
 * See the NOTICE file distributed with this work for additional
 * information regarding copyright ownership.
 *
 * This is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation; either version 2.1 of
 * the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this software; if not, write to the Free
 * Software Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA
 * 02110-1301 USA, or see the FSF site: http://www.fsf.org.
 */
package org.xwiki.contrib.replication.internal.instance;

import javax.inject.Provider;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.xwiki.contrib.replication.ReplicationException;
import org.xwiki.contrib.replication.ReplicationInstanceManager;
import org.xwiki.contrib.replication.internal.message.ReplicationInstanceMessageSender;
import org.xwiki.model.EntityType;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.EntityReference;
import org.xwiki.observation.remote.RemoteObservationManagerContext;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;

import com.xpn.xwiki.XWikiContext;
import com.xpn.xwiki.doc.XWikiDocument;
import com.xpn.xwiki.internal.event.XObjectUpdatedEvent;
import com.xpn.xwiki.objects.BaseObject;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Validate {@link ReplicationInstanceListener}.
 * 
 * @version $Id$
 */
@ComponentTest
class ReplicationInstanceListenerTest
{
    private static final DocumentReference INSTANCES_DOCUMENT = new DocumentReference("wiki", "space", "instances");

    @InjectMockComponents
    private ReplicationInstanceListener listener;

    @MockComponent
    private ReplicationInstanceStore store;

    @MockComponent
    private ReplicationInstanceManager instanceManager;

    @MockComponent
    private ReplicationInstanceMessageSender instanceSender;

    @MockComponent
    private RemoteObservationManagerContext remoteContext;

    @MockComponent
    private Provider<XWikiContext> xcontextProvider;

    private XWikiDocument document;

    private XObjectUpdatedEvent event;

    @BeforeEach
    void beforeEach()
    {
        EntityReference objectReference = new EntityReference(
            StandardReplicationInstanceClassInitializer.CLASS_FULLNAME + "[0]", EntityType.OBJECT, INSTANCES_DOCUMENT);
        this.event = new XObjectUpdatedEvent(objectReference);

        // The current instance has no status
        BaseObject oldObject = mock(BaseObject.class);
        BaseObject newObject = mock(BaseObject.class);
        when(this.store.toReplicationInstance(oldObject))
            .thenReturn(new DefaultReplicationInstance("old name", "uri", null, null, null));
        when(this.store.toReplicationInstance(newObject))
            .thenReturn(new DefaultReplicationInstance("new name", "uri", null, null, null));

        XWikiDocument originalDocument = mock(XWikiDocument.class);
        when(originalDocument.getXObject(objectReference)).thenReturn(oldObject);
        this.document = mock(XWikiDocument.class);
        when(this.document.getOriginalDocument()).thenReturn(originalDocument);
        when(this.document.getXObject(objectReference)).thenReturn(newObject);
    }

    @Test
    void currentInstanceUpdatedLocally() throws ReplicationException
    {
        this.listener.onEvent(this.event, this.document, null);

        verify(this.instanceSender).updateCurrentInstance();
    }

    @Test
    void currentInstanceUpdatedOnAnotherClusterNode() throws ReplicationException
    {
        when(this.remoteContext.isRemoteState()).thenReturn(true);

        this.listener.onEvent(this.event, this.document, null);

        // Still reload the instances on this node
        verify(this.instanceManager).reload();
        // But leave sending the update to the node where the modification happened
        verify(this.instanceSender, never()).updateCurrentInstance();
        verify(this.instanceSender, never()).updateCurrentInstance(any());
    }
}
