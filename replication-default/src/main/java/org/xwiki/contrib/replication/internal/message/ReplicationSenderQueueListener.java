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

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Provider;
import javax.inject.Singleton;

import org.xwiki.component.annotation.Component;
import org.xwiki.observation.AbstractEventListener;
import org.xwiki.observation.event.Event;

/**
 * Execute the actions on the sending queues of the current cluster node, whether they were triggered locally or
 * on another cluster node.
 * 
 * @version $Id$
 * @since 2.4.3
 */
@Component
@Named(ReplicationSenderQueueListener.NAME)
@Singleton
public class ReplicationSenderQueueListener extends AbstractEventListener
{
    /**
     * The name of this event listener (and its component hint at the same time).
     */
    public static final String NAME = "org.xwiki.contrib.replication.internal.message.ReplicationSenderQueueListener";

    @Inject
    private Provider<ReplicationSenderMessageQueues> queuesProvider;

    /**
     * Default constructor.
     */
    public ReplicationSenderQueueListener()
    {
        super(NAME, new ReplicationSenderQueueEvent());
    }

    @Override
    public void onEvent(Event event, Object source, Object data)
    {
        ReplicationSenderQueueEvent queueEvent = (ReplicationSenderQueueEvent) event;

        ReplicationSenderMessageQueue queue = this.queuesProvider.get().get(queueEvent.getInstanceURI());
        if (queue != null) {
            queueEvent.getAction().execute(queue);
        }
    }
}
