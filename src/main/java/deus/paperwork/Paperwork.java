package deus.paperwork;

import deus.paperwork.registry.PaperworkBlocks;
import deus.paperwork.entity.employee.job.EmployeeJobs;
import deus.paperwork.registry.PaperworkItems;
import deus.paperwork.core.util.PaperworkConfig;
import deus.utils.initializers.EntityInitializer;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import turniplabs.halplibe.HalpLibe;
import turniplabs.halplibe.util.GameStartEntrypoint;


public class Paperwork implements ModInitializer, GameStartEntrypoint {
	public static final String MOD_ID = HalpLibe.registerMod("paperwork", true);

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	static {
		PaperworkConfig.makeConfig();
	}

	@Override
	public void onInitialize() {
		PaperworkBlocks.initialize();
		PaperworkItems.initialize();
		// The jobs that ship with the mod, registered once on both sides in the
		// order the job stick cycles them.
		EmployeeJobs.registerBuiltInJobs();
		EntityInitializer.initialize("deus.paperwork");

		LOGGER.info("{} Core Initialized.", MOD_ID);


    }


	@Override
	public void beforeGameStart() {
		// Nothing client-side belongs here: this hook also runs on dedicated
		// servers. Client textures are registered by the client entrypoints.
	}

	@Override
	public void afterGameStart() {

	}
}
