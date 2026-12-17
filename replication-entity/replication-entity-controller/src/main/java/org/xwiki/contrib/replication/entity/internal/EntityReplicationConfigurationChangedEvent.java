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
package org.xwiki.contrib.replication.entity.internal;

import java.io.Serializable;

import org.xwiki.model.reference.EntityReference;
import org.xwiki.observation.event.Event;

/**
 * Event triggered when the replication configuration of an entity is stored. It's handled on every cluster node
 * (including the current one) by {@link EntityReplicationCleanupListener}, to make sure none of them keeps using the
 * previous configuration.
 * <p>
 * The following information are also sent:
 * <ul>
 * <li>source: null</li>
 * <li>data: null</li>
 * </ul>
 * 
 * @version $Id$
 * @since 2.4.3
 */
public class EntityReplicationConfigurationChangedEvent implements Event, Serializable
{
    private static final long serialVersionUID = 1L;

    private EntityReference reference;

    /**
     * Listener to all entities.
     */
    public EntityReplicationConfigurationChangedEvent()
    {
    }

    /**
     * @param reference the reference of the entity
     */
    public EntityReplicationConfigurationChangedEvent(EntityReference reference)
    {
        this.reference = reference;
    }

    /**
     * @return the reference of the entity
     */
    public EntityReference getReference()
    {
        return this.reference;
    }

    @Override
    public boolean matches(Object otherEvent)
    {
        return otherEvent instanceof EntityReplicationConfigurationChangedEvent;
    }
}
