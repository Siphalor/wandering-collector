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

import net.minecraft.ResourceLocationException;
import net.minecraft.resources.ResourceLocation;

public class IdReaderWriter implements TweedEntryReaderWriter<ResourceLocation, ConfigEntry<ResourceLocation>> {
	@Override
	public TweedReadResult<ResourceLocation> read(
			TweedDataReader reader,
			ConfigEntry<ResourceLocation> entry,
			TweedReadContext context
	) {
		try {
			if (!reader.peekToken().canReadAsString()) {
				TweedEntryReaderWriters.<ResourceLocation>noopReaderWriter().read(reader, entry, context);
				return TweedReadResult.error(TweedReadIssue.error("Expected string", context));
			}
			return TweedReadResult.ok(new ResourceLocation(reader.readToken().readAsString()));
		} catch (TweedDataReadException e) {
			return TweedReadResult.failed(TweedReadIssue.error(e, context));
		} catch (ResourceLocationException e) {
			return TweedReadResult.error(TweedReadIssue.error("Invalid identifier: " + e.getMessage(), context));
		}
	}

	@Override
	public void write(
			TweedDataVisitor writer,
			ResourceLocation value,
			ConfigEntry<ResourceLocation> entry,
			TweedWriteContext context
	) throws TweedDataWriteException {
		if (value == null) {
			writer.visitNull();
		} else {
			writer.visitString(value.toString());
		}
	}
}
