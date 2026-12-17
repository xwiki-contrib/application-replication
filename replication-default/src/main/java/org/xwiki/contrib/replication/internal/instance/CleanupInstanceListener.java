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

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Provider;
import javax.inject.Singleton;

import org.xwiki.component.annotation.Component;
import org.xwiki.contrib.replication.event.ReplicationInstanceUnregisteredEvent;
import org.xwiki.contrib.replication.internal.message.ReplicationSenderMessageQueue;
import org.xwiki.contrib.replication.internal.message.ReplicationSenderMessageQueues;
import org.xwiki.observation.AbstractEventListener;
import org.xwiki.observation.event.Event;

/**
 * @version $Id$
 * @since 2.0.0
 */
@Component
@Named(CleanupInstanceListener.NAME)
@Singleton
public class CleanupInstanceListener extends AbstractEventListener
{
    /**
     * The name of this event listener.
     */
    public static final String NAME = "CleanupInstanceListener";

    @Inject
    private Provider<ReplicationSenderMessageQueues> queuesProvider;

    /**
     * Default constructor.
     */
    public CleanupInstanceListener()
    {
        super(NAME, new ReplicationInstanceUnregisteredEvent());
    }

    @Override
    public void onEvent(Event event, Object source, Object data)
    {
        ReplicationInstanceUnregisteredEvent unregisteredEvent = (ReplicationInstanceUnregisteredEvent) event;

        // The event is triggered on every cluster node, each having its own queue
        ReplicationSenderMessageQueue queue = this.queuesProvider.get().get(unregisteredEvent.getURI());
        if (queue != null) {
            queue.purge();
        }
    }
}
