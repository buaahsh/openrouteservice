package org.heigit.ors.routing.graphhopper.extensions.util.parsers.wheelchair;

import com.graphhopper.reader.ReaderWay;
import com.graphhopper.routing.ev.BooleanEncodedValue;
import com.graphhopper.routing.ev.SimpleBooleanEncodedValue;
import com.graphhopper.routing.ev.WheelchairSurfaceQualityKnown;
import com.graphhopper.storage.IntsRef;
import org.heigit.ors.routing.graphhopper.extensions.WheelchairAttributes;
import org.heigit.ors.routing.graphhopper.extensions.storages.builders.WheelchairGraphStorageBuilder;

import java.util.Arrays;
import java.util.List;

import static org.heigit.ors.routing.graphhopper.extensions.reader.osmfeatureprocessors.OSMAttachedSidewalkProcessor.KEY_ORS_SIDEWALK_SIDE;

public class WheelchairSurfaceQualityKnownParser extends WheelchairBaseParser {
    public WheelchairSurfaceQualityKnownParser(){
        this.encoder = WheelchairSurfaceQualityKnown.create();
    }

    @Override
    public IntsRef handleWayTags(IntsRef edgeFlags, ReaderWay way, boolean ferry, IntsRef relationFlags) {
        /*beforeHandleWayTags(way);

        boolean separateFootway = isSeparateFootway(way);
        if(!separateFootway) {
            ((BooleanEncodedValue) encoder).setBool(false, edgeFlags, false);
            return edgeFlags;
        }

        boolean center = false;

        final List<String> keys = Arrays.asList("surface", "smoothness", "tracktype");

        boolean left = false;
        boolean right = false;

        for(String key : keys) {
            // Read center
            if (cleanedTags.containsKey(key)) {
                center = true;
            }

            // Read sides
            String[] tagValues = getSidedTagValue(key);
            if (tagValues[0] != null && !tagValues[0].isEmpty())
                left = true;
            if (tagValues[1] != null && !tagValues[1].isEmpty())
                right = true;
        }

        center = selectBooleanValueForSidewalkSide(way, center, left, right);*/

        WheelchairAttributesBuilder builder = new WheelchairAttributesBuilder();
        WheelchairAttributes at = builder.compute(way);

        boolean value = at.isSurfaceQualityKnown();

        ((SimpleBooleanEncodedValue) encoder).setBool(false, edgeFlags, value);
        return edgeFlags;
    }
}
