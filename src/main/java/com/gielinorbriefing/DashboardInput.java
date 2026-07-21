package com.gielinorbriefing;

import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.input.KeyListener;
import net.runelite.client.input.MouseListener;
import net.runelite.client.input.MouseWheelListener;

@Singleton
class DashboardInput implements MouseListener, MouseWheelListener, KeyListener
{
    private final GielinorDashboardOverlay overlay;
    private final DashboardButtonOverlay buttonOverlay;
    private DashboardWidgetType pressedWidget;
    private boolean dragged;

    @Inject
    DashboardInput(GielinorDashboardOverlay overlay, DashboardButtonOverlay buttonOverlay)
    {
        this.overlay = overlay;
        this.buttonOverlay = buttonOverlay;
    }

    @Override
    public MouseEvent mouseClicked(MouseEvent event)
    {
        if (!overlay.isOpen() && !event.isAltDown()
            && buttonOverlay.getBounds().contains(event.getPoint()))
        {
            overlay.toggleOpen();
            event.consume();
            return event;
        }
        if (!overlay.isOpen())
        {
            return event;
        }
        if (overlay.getCloseBounds().contains(event.getPoint()))
        {
            overlay.close();
            event.consume();
        }
        else if (overlay.getEditBounds().contains(event.getPoint()))
        {
            overlay.toggleEditing();
            event.consume();
        }
        else if (overlay.getPanelBounds().contains(event.getPoint()))
        {
            DashboardWidgetType type = overlay.widgetAt(event.getX(), event.getY());
            if (!overlay.isEditing() && type != null && event.getButton() == MouseEvent.BUTTON1)
            {
                overlay.activateWidget(type, event.getX(), event.getY());
            }
            event.consume();
        }
        return event;
    }

    @Override
    public MouseEvent mousePressed(MouseEvent event)
    {
        if (overlay.isOpen() && overlay.getPanelBounds().contains(event.getPoint()))
        {
            if (overlay.isEditing())
            {
                pressedWidget = overlay.widgetAt(event.getX(), event.getY());
                if (pressedWidget != null && event.getButton() == MouseEvent.BUTTON1)
                {
                    overlay.beginReorder(pressedWidget);
                }
            }
            dragged = false;
            event.consume();
        }
        return event;
    }

    @Override
    public MouseEvent mouseReleased(MouseEvent event)
    {
        if (pressedWidget != null)
        {
            if (dragged)
            {
                overlay.updateReorder(event.getX(), event.getY());
                overlay.commitReorder();
            }
            else if (event.getButton() == MouseEvent.BUTTON3)
            {
                overlay.toggleSpan(pressedWidget);
            }
            else if (event.getButton() == MouseEvent.BUTTON1)
            {
                overlay.toggleWidget(pressedWidget);
            }
            pressedWidget = null;
            overlay.clearReorder();
            event.consume();
        }
        else if (overlay.isOpen() && overlay.getPanelBounds().contains(event.getPoint()))
        {
            event.consume();
        }
        return event;
    }

    @Override
    public MouseEvent mouseDragged(MouseEvent event)
    {
        if (pressedWidget != null)
        {
            dragged = true;
            overlay.updateReorder(event.getX(), event.getY());
            event.consume();
        }
        return event;
    }

    @Override
    public MouseWheelEvent mouseWheelMoved(MouseWheelEvent event)
    {
        if (overlay.isOpen() && overlay.getPanelBounds().contains(event.getPoint()))
        {
            overlay.scroll(event.getWheelRotation() * 42);
            event.consume();
        }
        return event;
    }

    @Override
    public void keyPressed(KeyEvent event)
    {
        if (overlay.isOpen() && event.getKeyCode() == KeyEvent.VK_ESCAPE)
        {
            overlay.close();
            event.consume();
        }
    }

    @Override
    public void keyTyped(KeyEvent event)
    {
    }

    @Override
    public void keyReleased(KeyEvent event)
    {
    }

    @Override
    public MouseEvent mouseEntered(MouseEvent event)
    {
        return event;
    }

    @Override
    public MouseEvent mouseExited(MouseEvent event)
    {
        return event;
    }

    @Override
    public MouseEvent mouseMoved(MouseEvent event)
    {
        return event;
    }
}
