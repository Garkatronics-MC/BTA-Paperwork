package deus.paperwork.core.mixin;

import deus.brainless.agent.Agent;
import deus.brainless.agent.AgentMob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/// Accessor for the brain of a Brainless mob.
///
/// AgentMob caches its Agent in a private field without a setter, and a new
/// job needs a new Agent, so this accessor is the only way to cancel the
/// current run and drop the cached brain; the next agent() call rebuilds it
/// from the current job strategy.
///
/// Brainless is a mod, not Minecraft: remapping is off, or the field name
/// would be searched in the Minecraft mappings.
@Mixin(value = AgentMob.class, remap = false)
public interface IAgentMob {

	@Accessor("agent")
	Agent paperwork$getAgent();

	@Mutable
	@Accessor("agent")
	void paperwork$setAgent(Agent agent);

}
