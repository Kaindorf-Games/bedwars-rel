package at.kaindorf.games.events;

import at.kaindorf.games.tournament.models.structure.TournamentStructure;
import lombok.Getter;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class TournamentStartEvent extends Event implements Cancellable {

  private static final HandlerList handlers = new HandlerList();
  private boolean cancelled = false;

  public static HandlerList getHandlerList() {
    return TournamentStartEvent.handlers;
  }

  @Override
  public boolean isCancelled() {
    return this.cancelled;
  }

  @Override
  public void setCancelled(boolean b) {
    this.cancelled = b;
  }

  @Override
  public HandlerList getHandlers() {
    return TournamentStartEvent.handlers;
  }

}
