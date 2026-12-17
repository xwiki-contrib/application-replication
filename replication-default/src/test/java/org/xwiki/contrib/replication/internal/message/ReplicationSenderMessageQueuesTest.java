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
package org.xwiki.contrib.replication.internal.message;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.xwiki.contrib.replication.ReplicationException;
import org.xwiki.contrib.replication.ReplicationInstance;
import org.xwiki.contrib.replication.ReplicationInstance.Status;
import org.xwiki.contrib.replication.internal.instance.DefaultReplicationInstance;
import org.xwiki.observation.internal.DefaultObservationManager;
import org.xwiki.test.annotation.ComponentList;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Validate the actions on the sending queues in {@link ReplicationSenderMessageQueues} and
 * {@link ReplicationSenderQueueListener}.
 * 
 * @version $Id$
 */
@ComponentTest
@ComponentList({DefaultObservationManager.class, ReplicationSenderQueueListener.class})
class ReplicationSenderMessageQueuesTest
{
    private static final ReplicationInstance INSTANCE =
        new DefaultReplicationInstance("name", "uri", Status.REGISTERED, null, null);

    private static final ReplicationInstance OTHER_INSTANCE =
        new DefaultReplicationInstance("other", "other", Status.REGISTERED, null, null);

    @InjectMockComponents
    private ReplicationSenderMessageQueues queues;

    @MockComponent
    private ReplicationSenderMessageQueue queue;

    @BeforeEach
    void beforeEach() throws ReplicationException
    {
        this.queues.getOrCreate(INSTANCE);
    }

    @Test
    void purge()
    {
        this.queues.purge(INSTANCE);

        verify(this.queue).purge();
        verify(this.queue, never()).wakeUp();
    }

    @Test
    void wakeUp()
    {
        this.queues.wakeUp(INSTANCE);

        verify(this.queue).wakeUp();
        verify(this.queue, never()).purge();
    }

    @Test
    void getOrCreate() throws ReplicationException
    {
        assertSame(this.queue, this.queues.getOrCreate(INSTANCE));
        assertSame(this.queue, this.queues.get(INSTANCE.getURI()));
    }

    @Test
    void getOrCreateWhenStartFails() throws ReplicationException
    {
        ReplicationException exception = new ReplicationException("start failed");
        doThrow(exception).when(this.queue).start(OTHER_INSTANCE);

        assertSame(exception, assertThrows(ReplicationException.class, () -> this.queues.getOrCreate(OTHER_INSTANCE)));
        assertNull(this.queues.get(OTHER_INSTANCE.getURI()));
    }

    @Test
    void actionOnInstanceWithoutQueue()
    {
        this.queues.purge(OTHER_INSTANCE);
        this.queues.wakeUp(OTHER_INSTANCE);

        verify(this.queue, never()).purge();
        verify(this.queue, never()).wakeUp();
    }
}
