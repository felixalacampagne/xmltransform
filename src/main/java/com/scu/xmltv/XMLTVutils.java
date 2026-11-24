package com.scu.xmltv;

import java.text.SimpleDateFormat;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import javax.xml.transform.TransformerException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import com.scu.utils.NodeUtils;

public class XMLTVutils
{
private static Logger log = LoggerFactory.getLogger(XMLTVutils.class);

// This is intended to match something like:
// Short episode title: rest of description bla bla bla blab alblalbladelbllblblba
// Of course, as soon as I implemented this there were a rash of descriptions like:
// Pure description with no subtitle. Somewhere, over the rainbow; they decided to plant a : just for the hell of it.bla bla bla blab alblalbladelbl
// which results in ridiculously long episode sub-titles. No simple way to avoid this.
// It seems that \S matches all punctuation so try to ignore ":" which come after other punctuation.
// Might need to limit the number of characters before the ':' since sub-titles are usually quite short
// (yes there will be exceptions but long texts are not displayed well in the media player UI)
// Could also only look for a subtitle if there is epnum info.
private static final Pattern subtitPattern = Pattern.compile("^(?:\\.\\.\\.\\S.*?: )?([\\w ]*?): ");
public static ZoneId outputZone = ZoneId.of("Europe/Brussels");
public static ZoneId defaultInputZone = ZoneId.of("UTC");
   /**
    * SimpleDateFormat is too stupid to realise that not all of a date has been passed in,
    * ie 20060728 instead of 20060728000000 +0000.
    * So this method adjusts the pattern to fit the number of fields which have been supplied.
    * The string must contain an integral number of fields or an exception will still result
    * @param xmltvdatetime
    * @return
    */
   @Deprecated
   public static String getXMLTVDateFormat(String xmltvdatetime)
   {
   String pattern="";

      switch(xmltvdatetime.length())
      {
      case 4:
         pattern = "yyyy";
         break;
      case 6:
         pattern = "yyyyMM";
         break;
      case 8:
         pattern = "yyyyMMdd";
         break;
      case 10:
         pattern = "yyyyMMddHH";
         break;
      case 12:
         pattern = "yyyyMMddHHmm";
         break;
      case 14:
         pattern = "yyyyMMddHHmmss";
         break;
      case 18:  // Be version uses "200704071755 +0200"
         pattern = "yyyyMMddHHmm Z";
         break;
      default:
         pattern = "yyyyMMddHHmmss Z";
         break;
      }
      return pattern;
   }

   public static DateTimeFormatter getXMLTVDateFormatter(String xmltvdatetime)
   {
   DateTimeFormatter pattern;

      switch(xmltvdatetime.length())
      {
      case 4:
         pattern = DateTimeFormatter.ofPattern("yyyy").withZone(defaultInputZone);
         break;
      case 6:
         pattern = DateTimeFormatter.ofPattern("yyyyMM").withZone(defaultInputZone);
         break;
      case 8:
         pattern = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(defaultInputZone);
         break;
      case 10:
         pattern = DateTimeFormatter.ofPattern("yyyyMMddHH").withZone(defaultInputZone);
         break;
      case 12:
         pattern = DateTimeFormatter.ofPattern("yyyyMMddHHmm").withZone(defaultInputZone);
         break;
      case 14:
         pattern = DateTimeFormatter.ofPattern("yyyyMMddHHmmss").withZone(defaultInputZone);
         break;
      case 18:  // Be version uses "200704071755 +0200"
         pattern = DateTimeFormatter.ofPattern("yyyyMMddHHmm Z");
         break;
      default:
         pattern = DateTimeFormatter.ofPattern("yyyyMMddHHmmss Z");
         break;
      }
      return pattern;
   }
   
   @Deprecated
   public static Date getDateFromXmltv(String xmltvdatetime)
   {
      SimpleDateFormat sdf = new SimpleDateFormat();
      Date dt = null;
      try
      {
         sdf.applyPattern(getXMLTVDateFormat(xmltvdatetime));
         dt = sdf.parse(xmltvdatetime);
      }
      catch(Exception ex) {}

      return dt;
   }


    // Always returns the date with timezone default
	public static ZonedDateTime getZDateFromXmltv(String xmltvdatetime)
	{
		ZonedDateTime zdt;
		DateTimeFormatter format = getXMLTVDateFormatter(xmltvdatetime);
		zdt = ZonedDateTime.parse(xmltvdatetime, format);
		zdt = zdt.withZoneSameInstant(XMLTVutils.outputZone);
		return zdt;
	}

	public static String getXmltvFromZDate(ZonedDateTime zdt)
	{
		DateTimeFormatter format = getXMLTVDateFormatter("");
		String xmltv = format.format(zdt);
		return xmltv;
	}

	public static ZonedDateTime getQuantizedDate(ZonedDateTime zdt, int quantum, int direction)
	{
		int mins = zdt.getMinute();


		int off = mins % quantum;
		if(off == 0)
			return zdt;

		ZonedDateTime adj;
		if(direction < 0)
		{
			adj = zdt.minusMinutes(off);
		}
		else
		{
			adj = zdt.plusMinutes(quantum-off);
		}

		return adj;
	}

	public static Optional<String> getSubTitleFromDesc(String desc) {
	   String subtitle = null;
	   Matcher m = subtitPattern.matcher(desc);
	   if(m.find())
	   {
	      subtitle = m.group(1);
	      log.debug("getSubTitleFromDesc: found sub-title '{}' in '{}'", subtitle, desc);
	   }
	   return Optional.ofNullable(subtitle);
	}

	protected static void filterProgrammes(Document doc, Pattern pat) throws TransformerException
	{
	   NodeUtils nu = NodeUtils.getNodeUtils();
	   NodeList refchans = nu.getNodesByPath(doc, "/tv/channel");
	   List<String> refchanids = new ArrayList<>();

	   for(int idx=0 ; idx<refchans.getLength() ; idx++)
	   {
	      Node channel = refchans.item(idx);
	      String chanId = nu.getAttributeValue(channel, "id");
	      refchanids.add(chanId);
	   }

	   refchanids = refchanids.stream().filter(rc -> pat.matcher(rc).matches() ).collect(Collectors.toList());

	   // Now remove programmes from ref doc for channel ids not in the filtered list
	   NodeList progs = nu.getNodesByPath(doc, "/tv/programme");
	   Node tvNode = nu.getNodeByPath(doc, "/tv");
	   for(int i = 0; i <  progs.getLength(); i++)
	   {
	      Node refProg = progs.item(i);
	      String progchan = nu.getAttributeValue(refProg, "channel");
	      if( ! refchanids.contains(progchan))
	      {
	         log.debug("filterProgrammes: removing program: {}:{}", nu.getAttributeValue(refProg, "channel"),  nu.getNodeValue(refProg, "title"));
	         tvNode.removeChild(refProg);
	      }
	   }

	   // refDoc still contains the extra channels which should not appear in the channels list of the output document
	   for(int i = 0; i <  refchans.getLength(); i++)
	   {
	      Node channel = refchans.item(i);
	      String chanid = nu.getAttributeValue(channel, "id");
	      if( ! refchanids.contains(chanid))
	      {
	         tvNode.removeChild(channel);
	      }
	   }

	}


}
