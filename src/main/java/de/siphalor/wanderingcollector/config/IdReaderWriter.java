package de.siphalor.wanderingcollector.config;

import de.siphalor.tweed5.core.api.entry.ConfigEntry;
import de.siphalor.tweed5.serde.extension.api.TweedReadContext;
import de.siphalor.tweed5.serde.extension.api.TweedWriteContext;
import de.siphalor.tweed5.serde.extension.api.read.result.TweedReadIssue;
import de.siphalor.tweed5.serde.extension.api.read.result.TweedReadResult;
import de.siphalor.tweed5.serde.extension.api.readwrite.TweedEntryReaderWriter;
import de.siphalor.tweed5.serde.extension.api.readwrite.TweedEntryReaderWriters;
import de.siphalor.tweed5.serde_api.api.TweedDataReadException;
import de.siphalor.tweed5.serde_api.api.TweedDataReader;
import de.siphalor.tweed5.serde_api.api.TweedDataVisitor;
import de.siphalor.tweed5.serde_api.api.TweedDataWriteException;

import net.minecraft.IdentifierException;
//- import net.minecraft.ResourceLocationException;
import net.minecraft.resources.Identifier;
//- import net.minecraft.resources.ResourceLocation;

public class IdReaderWriter
		//# if MC_VERSION_NUMBER >= 12111
		implements TweedEntryReaderWriter<Identifier, ConfigEntry<Identifier>>
  		//# else
//- 		implements TweedEntryReaderWriter<ResourceLocation, ConfigEntry<ResourceLocation>>
//- 		//# end
{
	//# if MC_VERSION_NUMBER >= 12111
	@Override
	public TweedReadResult<Identifier> read(
			TweedDataReader reader,
			ConfigEntry<Identifier> entry,
			TweedReadContext context
	) {
		try {
			if (!reader.peekToken().canReadAsString()) {
				TweedEntryReaderWriters.<Identifier>noopReaderWriter().read(reader, entry, context);
				return TweedReadResult.error(TweedReadIssue.error("Expected string", context));
			}
			return TweedReadResult.ok(
					//# if MC_VERSION_NUMBER >= 12100
					Identifier.parse(
							//# else
							//- new ResourceLocation(
							//# end
							reader.readToken().readAsString()
					)
			);
		} catch (TweedDataReadException e) {
			return TweedReadResult.failed(TweedReadIssue.error(e, context));
		} catch (IdentifierException e) {
			return TweedReadResult.error(TweedReadIssue.error("Invalid identifier: " + e.getMessage(), context));
		}
	}
	//# else
	//- @Override
	//- public TweedReadResult<ResourceLocation> read(
	//- 		TweedDataReader reader,
	//- 		ConfigEntry<ResourceLocation> entry,
	//- 		TweedReadContext context
	//- ) {
	//- 	try {
	//- 		if (!reader.peekToken().canReadAsString()) {
	//- 			TweedEntryReaderWriters.<ResourceLocation>noopReaderWriter().read(reader, entry, context);
	//- 			return TweedReadResult.error(TweedReadIssue.error("Expected string", context));
	//- 		}
	//- 		return TweedReadResult.ok(
	//- 				//# if MC_VERSION_NUMBER >= 12100
	//- 				ResourceLocation.parse(
	//- 				//# else
	//- 				new ResourceLocation(
	//- 				//# end
	//- 						reader.readToken().readAsString()
	//- 				)
	//- 		);
	//- 	} catch (TweedDataReadException e) {
	//- 		return TweedReadResult.failed(TweedReadIssue.error(e, context));
	//- 	} catch (ResourceLocationException e) {
	//- 		return TweedReadResult.error(TweedReadIssue.error("Invalid identifier: " + e.getMessage(), context));
	//- 	}
	//- }
	//# end

	@Override
	public void write(
			TweedDataVisitor writer,
			//# if MC_VERSION_NUMBER >= 12111
			Identifier value,
			ConfigEntry<Identifier> entry,
			//# else
			//- ResourceLocation value,
			//- ConfigEntry<ResourceLocation> entry,
			//# end
			TweedWriteContext context
	) throws TweedDataWriteException {
		if (value == null) {
			writer.visitNull();
		} else {
			writer.visitString(value.toString());
		}
	}
}
