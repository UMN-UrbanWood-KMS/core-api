################################################################################
#     file: CLT-Spider.mysql
#   author: Ed Thomas
# modified: 29-November-2018
#  purpose: Preliminary/test-bed design of the mysql tables needed to store and
#           maintain the CLT Knowledge Base (CLT_KB) system. Running this script
#           will erase any existing data stored in the CLT_KB. Thus, run this
#           script only when initializing the database, or after a significant
#           re-design of the knowledge base.
#
#
#    Note: The status fields in the InformationLink
#          table indicate the status or degree of completeness of that entry in
#          the database. The potential values and meanings of the status variable
#          are:
#                        0 :: Explored, no Keywords
#                       10 :: Explored, has one or more keywords
#                       20 :: Unexplored, parent has keywords
#                 	30 :: Unexplored
#                       35 :: Profile incomplete (Organization and Contact tables only)
#                       40 :: Access disallowed in robots.txt
#                       50 :: Error condition/ web timeout
#
#   The InformationLinkCategory table lists popular/informative
#   categories that can be associated with data. This is not a fixed list and should be
#   expanded or shortened to suit the needs of the database and its users.
#
#   3-Nov-17: Added improved support for tracking the number of links that point to a web
#             or resource.  After examining the original definition, it was deemed to be
#             inadequate.
#   3-Nov-17: Added storage of the the main URL of each site to make statistical queries 
#             the resources of a single site easier.
#
#   7-Nov-17: Added preliminary support for country and language identifiers.  These are 
#             tentative and may change to support final design.  The countryCode identifiers
#             are based on the international calling code of the country.
#   19-Dec-17: Added ErrorLog table to store error and warning messages 
#             incurred during crawling.
#
#   28-Dec-17: Changed database name to UMN specified name. Updated Script to drop
#              tables before creation, rather than drop and recreate database.
#
################################################################################

#DROP DATABASE if exists cfans_oaespino_crawler;
#CREATE DATABASE cfans_oaespino_crawler;

USE cfans_oaespino_crawler;

DROP TABLE IF EXISTS InformationLink;

create table InformationLink(
       linkID			int NOT NULL,
       linkURL                  varchar(512),
       mainURL                  varchar(256),
       linkTitle       	        varchar(256),  
       linkType                 varchar(256) default 'other' not null,
       category			varchar(256),
       synopsis                 varchar(1024),
       authors                  varchar(256),
       keywords                 varchar(256),
       downloadPath		varchar(1024),
       referrerID		int,   
       discovered		date,
       lastExplored		date,
       keywordCount		int,
       languageCode             int,
       countryCode 		int,
       status                   int,
       level			int,
       goLive                   boolean,
       isRelevant                   boolean,
       
       primary key (linkID),

       index (linkID),
       index (linkURL),
       index (mainURL),
       index (lastExplored)
);


CREATE INDEX live_index on InformationLink (goLive) using BTREE;
CREATE INDEX linktype_index on InformationLink (linkType) using BTREE;
CREATE INDEX linktype_live_index on InformationLink (linkType, goLive) using BTREE;
CREATE INDEX relevant_index on InformationLink (isRelevant) using BTREE;
CREATE INDEX live_relevant_index on InformationLink (goLIve, isRelevant) using BTREE;
CREATE INDEX category_live_index on InformationLink (category, goLive) using BTREE;
CREATE INDEX status_index on InformationLink (status) using BTREE;


DROP TABLE IF EXISTS ReferrerTrack;

create table ReferrerTrack (
        sourceID          int NOT NULL,
        destID            int NOT NULL,

        primary key (sourceID, destID),
        index (sourceID),
        index (destID)
);


DROP TABLE IF EXISTS TrackLinkID;

create table TrackLinkID (
       linkID		int
);

insert into TrackLinkID values(100);

DROP TABLE IF EXISTS ErrorLog;

create table ErrorLog (
        linkID         int,
        linkURL        varchar(256),
        encountered    datetime DEFAULT NOW(),
        isError        boolean,
        message        varchar(256),

        index (linkID),
        index (linkURL),
        index(encountered)
);

DROP TABLE IF EXISTS KeywordLinkage;

create table KeywordLinkage(
       linkID		int NOT NULL,
       keywordID	int NOT NULL,

       primary key (linkID, keywordID)
);


##############################################################################################
#
# Create specialized views that provide quick means of ranking and developing
# counts/statistics for informationLink and related tables.
#
##############################################################################################

DROP VIEW IF EXISTS keywordcounts;
create view keywordcounts as select count(keywordlinkage.linkID) as occurence, keyword from keywords, keywordlinkage, informationlink where keywords.keywordID=keywordlinkage.keywordID  and keywordlinkage.linkID = informationlink.linkID and isRelevant=true group by keyword order by Occurence desc;


DROP VIEW IF EXISTS categorycounts;
create view categorycounts as select count(linkID) as occurence, category from informationlink where category is not null and category != 'undefined' and isRelevant is true group by category order by Occurence desc;


DROP VIEW IF EXISTS relevantlinksexplored;
create view relevantlinksexplored as select lastExplored, count(linkID) as linkcount from informationlink where isRelevant = true and status = 10 group by lastExplored;


DROP VIEW IF EXISTS unexploredlinkdiscoveries;
create view unexploredlinkdiscoveries as select discovered, count(linkID) as linkCount from informationlink where status=30 group by discovered;


DROP VIEW IF EXISTS all_linksexplored;
create view all_linksexplored as select lastexplored, count(linkID) as linkcount from informationlink where status != 30 group by lastExplored;


DROP VIEW IF EXISTS linkcountbyurl;
create view linkcountbyurl as select mainURL, count(linkID) as linkCount from informationlink group by mainURL order by linkCount desc;


DROP VIEW IF EXISTS relevantcountbyurl;
create view relevantcountbyurl as select mainURL, count(linkID) as relevantCount from informationlink where isRelevant is true  group by mainURL order by relevantCount desc;


DROP VIEW IF EXISTS relevantcountbycategorybyurl;
create view relevantcountbycategorybyurl as select mainURL, category, count(linkID) as relevantCount from informationlink where isRelevant is true group by mainURL, category order by mainURL, relevantCount desc;


DROP VIEW IF EXISTS linkrank;
CREATE VIEW linkrank as select linkID, count(destID) as referrerCount, keywordCount, isRelevant from informationlink, referrertrack where linkID = destID group by linkID order by referrerCount desc;


DROP TABLE IF EXISTS Languages;

CREATE TABLE Languages (
    	languageCode             int,
    	description              varchar(20),
   
    	PRIMARY KEY (languageCode),
	
	INDEX (languageCode)
);

insert into Languages values (1, 'English');
insert into Languages values (2, 'Spanish');
insert into Languages values (3, 'French');
insert into Languages values (4, 'German');
insert into Languages values (5, 'Soumi');
insert into Languages values (6, 'Japanese');
insert into Languages values (99, 'Other');


#Do we want to do countries or regions?
DROP TABLE IF EXISTS Countries;

CREATE TABLE Countries (
	countryCode 		int,
	name 		        varchar(30),
   
    	PRIMARY KEY (countryCode),
	
	INDEX (countryCode)
);

insert into Countries values (1,   'United States');
insert into Countries values (10,  'Canada'); 
insert into Countries values (52,  'Mexico');
insert into Countries values (81,  'Japan');
insert into Countries values (44,  'United Kingdom');
insert into Countries values (61,  'Australia');
insert into Countries values (49,  'Germany');
insert into Countries values (33,  'France');
insert into Countries values (32,  'Belgium');
insert into Countries values (31,  'Netherlands');
insert into Countries values (46,  'Sweden');
insert into Countries values (358, 'Finland');
insert into Countries values (41,  'Switzerland');
insert into Countries values (47,  'Norway');
insert into Countries values (7,   'Russia');
insert into Countries values (999, 'Other');


DROP TABLE IF EXISTS categories;

CREATE TABLE categories (
       category_id	 int(11) NOT NULL AUTO_INCREMENT,
       category_name	  varchar(50) NOT NULL,
       
       PRIMARY KEY (category_id),
       UNIQUE KEY category_name (category_name)
);

insert into categories VALUES (1,  'ALTERNATE CONFIGURATIONS');
insert into categories VALUES (2,  'BUILDING CODE');
insert into categories VALUES (3,  'BUILDING PROJECTS');
insert into categories VALUES (4,  'DURABILITY');
insert into categories VALUES (5,  'ECONOMIC');
insert into categories VALUES (6,  'ENVIRONMENTAL');
insert into categories VALUES (7,  'FIRE PERFORMANCE');
insert into categories VALUES (8,  'MANUFACTURERS');
insert into categories VALUES (9,  'MANUFACTURING');
insert into categories VALUES (10, 'MARKET');
insert into categories VALUES (11, 'MECHANICAL');
insert into categories VALUES (12, 'MOISURE PERFORMANCE');
insert into categories VALUES (13, 'RAW MATERIAL');
insert into categories VALUES (14, 'SEISMIC');
insert into categories VALUES (15, 'STANDARDS');
insert into categories VALUES (16, 'STRUCTURAL PERFORMANCE');
insert into categories VALUES (17, 'TALL BUILDINGS');
insert into categories VALUES (18, 'VIBRATION');


DROP TABLE IF EXISTS type;

CREATE TABLE type (
       TYPE_ID 	  int(11) NOT NULL AUTO_INCREMENT,
       TYPE_NAME  varchar(50) NOT NULL,
       PRIMARY KEY (TYPE_ID)
);

INSERT INTO type VALUES (1,'RESEARCH PAPER');
INSERT INTO type VALUES (2,'JOURNAL');
INSERT INTO type VALUES (3,'NEWSPAPER ARTICLE');
INSERT INTO type VALUES (4,'TEST');

DROP TABLE IF EXISTS Keywords;

create table Keywords (
       keyword		varchar(40) NOT NULL,
       keywordID	int NOT NULL,
      
       primary key (keywordID)
);


################################################################################
##
##  Search keywords are divided into distinct groups corresponding to different
##  potential search areas that could be conducted on CLT's. The first keyword
##  set, 100 series, are CLT specific keywords that must be found for a site to
##  be indexed. If none of these keywords are found on a site, then no search 
##  is made for the other keywords.
##
##  Omar, you have a better idea about the keyword groupings than me.  You may
##  want to regroup them into different areas, or do away with the grouping
##  approach altogether.
##
#################################################################################
##
##			100 Series Keywords
##
################################################################################
insert into Keywords values('CLT',			100);
insert into Keywords values('CROSS-LAM',		102);
insert into Keywords values('CROSS-LAMINATED-PANELS',	104);
insert into Keywords values('CROSS-LAMINATED PANELS',	106);
insert into Keywords values('CROSS LAMINATED PANELS',	108);
insert into Keywords values('CROSS-LAMINATED-TIMBER',	110);
insert into Keywords values('CROSS-LAMINATED TIMBER',	112);
insert into Keywords values('CROSS LAMINATED TIMBER',	114);
insert into Keywords values('DOWEL-LAMINATED-TIMBER',   115);
insert into Keywords values('DLT',                      116);
##insert into Keywords values('GLT', 	     		117); ## Removed glulam keywords 11-Oct-2017
##insert into Keywords values('GLUED-LAMINATED-TIMBER',	118);
##insert into Keywords values('GLUED-LAMINATED TIMBER',	120);
##insert into Keywords values('GLUED LAMINATED TIMBER',	122);
insert into Keywords values('HEAVY TIMBER',  		124);
insert into Keywords values('HEAVY-TIMBER',		126);
insert into Keywords values('KREUZ LAGEN HOLZ',		128);
insert into Keywords values('KLH',			129);
insert into Keywords values('MASS-TIMBER',		130);
insert into Keywords values('MASS TIMBER',		132);
insert into Keywords values('MASSIVE TIMBER',		134);
insert into Keywords values('NLT',   			136);
insert into Keywords values('NAILED-LAMINATED-TIMBER',	138);
insert into Keywords values('NAILED-LAMINATED TIMBER',	140);
insert into Keywords values('NAILED LAMINATED TIMBER',	142);
insert into Keywords values('WCC',  	      		144);
insert into Keywords values('WOOD CONCRETE COMPOSITE',	146);
insert into Keywords values('X-LAM',	   		148);
insert into Keywords values('XLAM',	   		149);


#################################################################################
##
##		200 Series Keywords -- Design Elements/Criteria
##
################################################################################
insert into Keywords values('ACOUSTIC',			200);
insert into Keywords values('CONNECTION',		205);
insert into Keywords values('CONNECTORS',		210);
insert into Keywords values('CREEP',			215);
insert into Keywords values('DEFLECTION',		220);
insert into Keywords values('DENSITY',			225);
insert into Keywords values('DIMENSIONS',		230);
insert into Keywords values('LATERAL LOAD',		234);
insert into Keywords values('LOAD',  			238);
insert into Keywords values('MODULUS',			242);
insert into Keywords values('PROPERTIES',		244);
insert into Keywords values('RESEARCH',			248);
insert into Keywords values('SEISMIC',			252);
insert into Keywords values('SHEAR',			256);
insert into Keywords values('SPAN',			260);
insert into Keywords values('SPECIFICATION',		264);
insert into Keywords values('STIFFNESS',		268);
insert into Keywords values('STRENGTH',			272);
insert into Keywords values('STRUCTURAL',		276);
insert into Keywords values('STRUCTURAL PERFORMANCE',	280);
insert into Keywords values('THERMAL',			282);


#################################################################################
##
##		300 Series Keywords -- Manufacture
##
################################################################################
insert into Keywords values('COST',			310);
insert into Keywords values('GLUE',			320);
insert into Keywords values('LAMINATIONS',		330);
insert into Keywords values('MANUFACTURER',		340);
insert into Keywords values('RESIN',			350);
insert into Keywords values('THICKNESS',		360);


#################################################################################
##
##		400 Series Keywords -- Construction
##
################################################################################
insert into Keywords values('ARCHITECT',		  400);
insert into Keywords values('BIM',			  405);
insert into Keywords values('BLUE PRINT',		  410);
insert into Keywords values('BUILDER',			  415);
insert into Keywords values('BUILDING CODE',		  420);
insert into Keywords values('BUILDING INFORMATION MODEL', 425);
insert into Keywords values('BUILDING PERMIT',	  	  430);
insert into Keywords values('BUILDING SYSTEM',		  435);
insert into Keywords values('CONTRACTOR',		  440);
insert into Keywords values('CONSTRUCTION',		  445);
insert into Keywords values('DESIGN',			  450);
insert into Keywords values('INSTALLATION',		  455);
insert into Keywords values('MECHANICAL SYSTEM',	  460);
insert into Keywords values('PROJECTS',			  465);


#################################################################################
##
##		500 Series Keywords -- Environment/Conservation
##
################################################################################
insert into Keywords values('GREEN CONSTRUCTION',	520);
insert into Keywords values('LOW-VALUED',		530);
insert into Keywords values('RESOURCE USE',		540);
insert into Keywords values('SMALL DIAMETER',		550);
insert into Keywords values('SUSTAINABILITY',		560);


#################################################################################
##
##		600 Series Keywords -- Habitability / Safety
##
################################################################################
insert into Keywords values('ATMOSPHERE',		600);
insert into Keywords values('COURT',			605);
insert into Keywords values('DURABILITY',		610);
insert into Keywords values('FIRE',			615);
insert into Keywords values('LEGAL',			620);
insert into Keywords values('MAINTENANCE',		625);
insert into Keywords values('MOISTURE',			630);
insert into Keywords values('NOISE',			635);
insert into Keywords values('SUIT',			660);
insert into Keywords values('SOUND PROOFING',		665);
insert into Keywords values('VIBRATION',		680);


#################################################################################
##
##		700 Series Keywords -- Market Acceptance
##
################################################################################
insert into Keywords values('ADOPTION',			700);
insert into Keywords values('COST COMPARISON',		720);
insert into Keywords values('INNOVATION',		735);
insert into Keywords values('MARKETING',		750);


#################################################################################
##
##		800 Series Keywords -- Completed Structures
##
################################################################################
insert into Keywords values('BUILDINGS',		810);
insert into Keywords values('COMPLETED',		820);
insert into Keywords values('FINISHED',			830);
insert into Keywords values('HIGH-RISE',		840);
insert into Keywords values('HOMES',			845);


#################################################################################
##
##		9000 Series Keywords -- Tree Species
##
################################################################################
insert into Keywords values ('ALDER',	             9000);
insert into Keywords values ('ASH',	             9001);
insert into Keywords values ('ASPEN',	             9002);
insert into Keywords values ('BALSA',	             9003);
insert into Keywords values ('BASSWOOD',             9004);
insert into Keywords values ('BEECH',                9005);
insert into Keywords values ('BIRCH',                9006);
insert into Keywords values ('YELLOW BIRCH',	     9040);  
insert into Keywords values ('PAPER BIRCH',	     9041);  
insert into Keywords values ('BLACK BIRCH',	     9042);  
insert into Keywords values ('BUCKEYE',              9007);
insert into Keywords values ('BUTTERNUT',            9008);
insert into Keywords values ('CHERRY',               9009);
insert into Keywords values ('COTTONWOOD',           9010);
insert into Keywords values ('CHESTNUT',             9011);
insert into Keywords values ('ELM',                  9012);
insert into Keywords values ('HACKBERRY',            9013);
insert into Keywords values ('HACKMATACK',           9043); 
insert into Keywords values ('HICKORY',              9014);
insert into Keywords values ('GUM',                  9015);
insert into Keywords values ('LOCUST',               9016);
insert into Keywords values ('MAPLE',                9017);
insert into Keywords values ('RED MAPLE',	     9034);  
insert into Keywords values ('SOFT MAPLE',	     9035);  
insert into Keywords values ('HARD MAPLE',	     9036);  
insert into Keywords values ('SILVER MAPLE',	     9037);  
insert into Keywords values ('STRIPED MAPLE',	     9038);  
insert into Keywords values ('SUGAR MAPLE',	     9039);  
insert into Keywords values ('NON-CONIFEROUS',       9018);
insert into Keywords values ('OAK',                  9019);
insert into Keywords values ('OAK RED',              9020);
insert into Keywords values ('OAK NORTHERN RED',     9021);
insert into Keywords values ('OAK SOUTHERN RED',     9022);
insert into Keywords values ('OAK WHITE',            9023);
insert into Keywords values ('OAK CHESTNUT',         9024);
insert into Keywords values ('PECAN',                9025);
insert into Keywords values ('POPLAR',               9026);
insert into Keywords values ('POPLAR BALSAM',        9027);
insert into Keywords values ('POPLAR YELLOW',        9028);
insert into Keywords values ('TUPELO',               9029);
insert into Keywords values ('WALNUT',               9030);
insert into Keywords values ('WILLOW',               9031);
insert into Keywords values ('MAGNOLIA',             9032);
insert into Keywords values ('CUCUMBER',             9033);

# Softwoods
insert into Keywords values ('CEDAR',                9101);
insert into Keywords values ('CYPRESS',              9102);
insert into Keywords values ('CONIFEROUS',           9103);
insert into Keywords values ('DOUGLAS FIR',          9104);
insert into Keywords values ('FIR',                  9140);  
insert into Keywords values ('SILVER FIR',	     9141);  
insert into Keywords values ('BALSAM FIR',	     9142);  
insert into Keywords values ('FRASIER FIR',	     9143);  
insert into Keywords values ('HEMLOCK',              9105);
insert into Keywords values ('JUNIPER',              9106);
insert into Keywords values ('LARCH',                9107);
insert into Keywords values ('PINE',                 9108);
insert into Keywords values ('PINE JACK',            9109);
insert into Keywords values ('PINE LODGEPOLE',       9110);
insert into Keywords values ('PINE MONTEREY',        9111);
insert into Keywords values ('PINE PONDEROSA',       9112);
insert into Keywords values ('PINE RADIATA',         9139);  
insert into Keywords values ('PINE RED',             9113);
insert into Keywords values ('PINE SCOTS',           9114);
insert into Keywords values ('PINE SUGAR',           9115);
insert into Keywords values ('PINE WHITE',           9116);
insert into Keywords values ('PINE EASTERN WHITE',   9117);
insert into Keywords values ('PINE WESTERN WHITE',   9118);
insert into Keywords values ('PINE SOUTHERN YELLOW', 9119);
insert into Keywords values ('PINE LOBLOLLY',        9120);
insert into Keywords values ('PINE LONGLEAF',        9121);
insert into Keywords values ('PINE PITCH',           9122);
insert into Keywords values ('PINE SHORTLEAF',       9123);
insert into Keywords values ('SPRUCE-PINE-FIR',      9124);
insert into Keywords values ('SPRUCE',               9125);
insert into Keywords values ('SPRUCE BLACK ',        9126);
insert into Keywords values ('SPRUCE NORWAY',        9127);
insert into Keywords values ('SPRUCE RED ',          9128);
insert into Keywords values ('SPRUCE SITKA ',        9129);
insert into Keywords values ('SPRUCE WHITE',         9130);
insert into Keywords values ('REDCEDAR',             9131);
insert into Keywords values ('EASTERN REDCEDAR',     9132);
insert into Keywords values ('WESTERN REDCEDAR',     9133);
insert into Keywords values ('REDWOOD',              9134);
insert into Keywords values ('TAMARACK',             9135);
insert into Keywords values ('WHITECEDAR',           9136);
insert into Keywords values ('WHITECEDAR NORTHERN',  9137);
insert into Keywords values ('WHITECEDAR ATLANTIC',  9138);


#Tropical
insert into Keywords values ('ABACHI',               9201);
insert into Keywords values ('ARUACARIA',            9202);
insert into Keywords values ('BALSA',                9203);
insert into Keywords values ('BUBINGA',              9204);
insert into Keywords values ('CORKWOOD',             9205);
insert into Keywords values ('EBONY',                9206);
insert into Keywords values ('EUCALYPTUS',           9207);
insert into Keywords values ('GREENHEART',           9208);
insert into Keywords values ('LYPTUS',               9209);
insert into Keywords values ('JARRAH',               9210);
insert into Keywords values ('KAURI',                9211);
insert into Keywords values ('KARRI',                9212);
insert into Keywords values ('MAHOGANY',             9213);
insert into Keywords values ('MAHOGANY, AFRICAN',    9214);
insert into Keywords values ('MAHOGANY, BIGLEAF',    9215);
insert into Keywords values ('MERANTI',              9216);
insert into Keywords values ('MERBAU',               9217);
insert into Keywords values ('OKOUME',               9218);
insert into Keywords values ('PADAUK',               9219);
insert into Keywords values ('PURPLEHEART',          9220);
insert into Keywords values ('REDHEART',             9221);
insert into Keywords values ('ROSEWOOD',             9222);
insert into Keywords values ('SANDALWOOD',           9223);
insert into Keywords values ('SAPELE',               9225);
insert into Keywords values ('SPANISH-CEDAR',        9226);
insert into Keywords values ('TEAK',                 9227);
insert into Keywords values ('WENGE',                9228);
insert into Keywords values ('MAHOGANY, HONDURAS',   9229);


#Alternate Species Names
insert into Keywords values ('YELLOW PINE',          9300);
insert into Keywords values ('YELLOW POPLAR',        9301);
insert into Keywords values ('AFRICAN MAHOGANY',     9302);
insert into Keywords values ('BIGLEAF MAHOGANY',     9303);
insert into Keywords values ('BALSAM POPLAR',        9304);
insert into Keywords values ('YELLOW POPLAR',        9305);
insert into Keywords values ('TULIP POPLAR',         9306);
insert into Keywords values ('SPANISH CEDAR',        9307);
insert into Keywords values ('RED OAK',              9308);
insert into Keywords values ('NORTHERN RED OAK',     9309);
insert into Keywords values ('SOUTHERN RED OAK',     9310);
insert into Keywords values ('WHITE OAK',            9311);
insert into Keywords values ('CHESTNUT OAK',         9312);
insert into Keywords values ('EASTERN REDCEDAR',     9313);
insert into Keywords values ('WESTERN REDCEDAR',     9314);
insert into Keywords values ('JACK PINE',            9315);
insert into Keywords values ('LODGEPOLE PINE',       9316);
insert into Keywords values ('MONTEREY PINE',        9317);
insert into Keywords values ('PONDEROSA PINE',       9318);
insert into Keywords values ('RED PINE',             9319);
insert into Keywords values ('SCOTS PINE',           9320);
insert into Keywords values ('SUGAR PINE',           9321);
insert into Keywords values ('WHITE PINE',           9322);
insert into Keywords values ('EASTERN WHITE PINE',   9323);
insert into Keywords values ('WESTERN WHITE PINE',   9324);
insert into Keywords values ('SOUTHERN YELLOW PINE', 9325);
insert into Keywords values ('LOBLOLLY PINE',        9326);
insert into Keywords values ('LONGLEAF PINE',        9327);
insert into Keywords values ('PITCH PINE',           9328);
insert into Keywords values ('SHORTLEAF PINE',       9329);
insert into Keywords values ('NORTHERN WHITECEDAR',  9330);
insert into Keywords values ('ATLANTIC WHITECEDAR',  9331);
insert into Keywords values ('BLACK SPRUCE',         9332);
insert into Keywords values ('NORWAY SPRUCE',        9333);
insert into Keywords values ('RED SPRUCE',           9334);
insert into Keywords values ('SITKA SPRUCE',         9335);
insert into Keywords values ('WHITE SPRUCE',         9336);
insert into Keywords values ('SPF',                  9337);
insert into Keywords values ('YELLOW-PINE',          9338);
insert into Keywords values ('RADIATA',              9339); 
insert into Keywords values ('EASTERN REDCEDAR',     9340);
insert into Keywords values ('EASTERN RED CEDAR',    9341);
insert into Keywords values ('WESTERN REDCEDAR',     9342);
insert into Keywords values ('WESTERN RED CEDAR',    9343);
insert into Keywords values ('BIRCH YELLOW',         9344);
insert into Keywords values ('BIRCH PAPER',          9345);
insert into Keywords values ('BIRCH BLACK',          9346);
insert into Keywords values ('WHITE WALNUT',         9347);
insert into Keywords values ('WALNUT WHITE',         9348);
insert into Keywords values ('MAPLE HARD',           9349);
insert into Keywords values ('MAPLE RED',            9350);
insert into Keywords values ('MAPLE SILVER',         9351);
insert into Keywords values ('MAPLE SOFT',           9352);
insert into Keywords values ('MAPLE STRIPED',        9353);
insert into Keywords values ('MAPLE SUGAR',          9354);
insert into Keywords values ('BLACK WALNUT',         9355);
insert into Keywords values ('WALNUT BLACK',         9356);


#
#  TLD_Country_Codes lists the top level Domain (TLD) extensions 
#  as defined by ICANN.  This data is used the crawler to 
#  determine the mainURL.
# 

DROP TABLE IF EXISTS TLD_Country_Codes;
CREATE TABLE TLD_Country_Codes (
       code	          char(2) NOT NULL,
       countryName	  varchar(50) NOT NULL,
       
       PRIMARY KEY (code)
);

insert into TLD_Country_Codes values ('AD', 'Andorra');
insert into TLD_Country_Codes values ('AE', 'United Arab Emirates');
insert into TLD_Country_Codes values ('AF', 'Afghanistan');
insert into TLD_Country_Codes values ('AG', 'Antigua and Barbuda');
insert into TLD_Country_Codes values ('AI', 'Anguilla');
insert into TLD_Country_Codes values ('AL', 'Albania');
insert into TLD_Country_Codes values ('AM', 'Armenia');
insert into TLD_Country_Codes values ('AN', 'Netherlands Antilles');
insert into TLD_Country_Codes values ('AO', 'Angola');
insert into TLD_Country_Codes values ('AQ', 'Antarctica');
insert into TLD_Country_Codes values ('AR', 'Argentina');
insert into TLD_Country_Codes values ('AS', 'American Samoa');
insert into TLD_Country_Codes values ('AT', 'Austria');
insert into TLD_Country_Codes values ('AU', 'Australia');
insert into TLD_Country_Codes values ('AW', 'Aruba');
insert into TLD_Country_Codes values ('AZ', 'Azerbaijan');
insert into TLD_Country_Codes values ('BA', 'Bosnia and Herzegovina');
insert into TLD_Country_Codes values ('BB', 'Barbados');
insert into TLD_Country_Codes values ('BD', 'Bangladesh');
insert into TLD_Country_Codes values ('BE', 'Belgium');
insert into TLD_Country_Codes values ('BF', 'Burkina Faso');
insert into TLD_Country_Codes values ('BG', 'Bulgaria');
insert into TLD_Country_Codes values ('BH', 'Bahrain');
insert into TLD_Country_Codes values ('BI', 'Burundi');
insert into TLD_Country_Codes values ('BJ', 'Benin');
insert into TLD_Country_Codes values ('BM', 'Bermuda');
insert into TLD_Country_Codes values ('BN', 'Brunei Darussalam');
insert into TLD_Country_Codes values ('BO', 'Bolivia');
insert into TLD_Country_Codes values ('BR', 'Brazil');
insert into TLD_Country_Codes values ('BS', 'Bahamas');
insert into TLD_Country_Codes values ('BT', 'Bhutan');
insert into TLD_Country_Codes values ('BV', 'Bouvet Island');
insert into TLD_Country_Codes values ('BW', 'Botswana');
insert into TLD_Country_Codes values ('BY', 'Belarus');
insert into TLD_Country_Codes values ('BZ', 'Belize');
insert into TLD_Country_Codes values ('CA', 'Canada');
insert into TLD_Country_Codes values ('CC', 'Cocos (Keeling) Islands');
insert into TLD_Country_Codes values ('CF', 'Central African Republic');
insert into TLD_Country_Codes values ('CG', 'Congo');
insert into TLD_Country_Codes values ('CH', 'Switzerland');
insert into TLD_Country_Codes values ('CI', 'Cote DIvoire (Ivory Coast)');
insert into TLD_Country_Codes values ('CK', 'Cook Islands');
insert into TLD_Country_Codes values ('CL', 'Chile');
insert into TLD_Country_Codes values ('CM', 'Cameroon');
insert into TLD_Country_Codes values ('CN', 'China');
insert into TLD_Country_Codes values ('CO', 'Colombia');
insert into TLD_Country_Codes values ('CR', 'Costa Rica');
insert into TLD_Country_Codes values ('CS', 'Czechoslovakia (former)');
insert into TLD_Country_Codes values ('CU', 'Cuba');
insert into TLD_Country_Codes values ('CV', 'Cape Verde');
insert into TLD_Country_Codes values ('CX', 'Christmas Island');
insert into TLD_Country_Codes values ('CY', 'Cyprus');
insert into TLD_Country_Codes values ('CZ', 'Czech Republic');
insert into TLD_Country_Codes values ('DE', 'Germany');
insert into TLD_Country_Codes values ('DJ', 'Djibouti');
insert into TLD_Country_Codes values ('DK', 'Denmark');
insert into TLD_Country_Codes values ('DM', 'Dominica');
insert into TLD_Country_Codes values ('DO', 'Dominican Republic');
insert into TLD_Country_Codes values ('DZ', 'Algeria');
insert into TLD_Country_Codes values ('EC', 'Ecuador');
insert into TLD_Country_Codes values ('EE', 'Estonia');
insert into TLD_Country_Codes values ('EG', 'Egypt');
insert into TLD_Country_Codes values ('EH', 'Western Sahara');
insert into TLD_Country_Codes values ('ER', 'Eritrea');
insert into TLD_Country_Codes values ('ES', 'Spain');
insert into TLD_Country_Codes values ('ET', 'Ethiopia');
insert into TLD_Country_Codes values ('FI', 'Finland');
insert into TLD_Country_Codes values ('FJ', 'Fiji');
insert into TLD_Country_Codes values ('FK', 'Falkland Islands (Malvinas)');
insert into TLD_Country_Codes values ('FM', 'Micronesia');
insert into TLD_Country_Codes values ('FO', 'Faroe Islands');
insert into TLD_Country_Codes values ('FR', 'France');
insert into TLD_Country_Codes values ('FX', 'France, Metropolitan');
insert into TLD_Country_Codes values ('GA', 'Gabon');
insert into TLD_Country_Codes values ('GB', 'Great Britain (UK)');
insert into TLD_Country_Codes values ('GD', 'Grenada');
insert into TLD_Country_Codes values ('GE', 'Georgia');
insert into TLD_Country_Codes values ('GF', 'French Guiana');
insert into TLD_Country_Codes values ('GH', 'Ghana');
insert into TLD_Country_Codes values ('GI', 'Gibraltar');
insert into TLD_Country_Codes values ('GL', 'Greenland');
insert into TLD_Country_Codes values ('GM', 'Gambia');
insert into TLD_Country_Codes values ('GN', 'Guinea');
insert into TLD_Country_Codes values ('GP', 'Guadeloupe');
insert into TLD_Country_Codes values ('GQ', 'Equatorial Guinea');
insert into TLD_Country_Codes values ('GR', 'Greece');
insert into TLD_Country_Codes values ('GS', 'S. Georgia and S. Sandwich Isls.');
insert into TLD_Country_Codes values ('GT', 'Guatemala');
insert into TLD_Country_Codes values ('GU', 'Guam');
insert into TLD_Country_Codes values ('GW', 'Guinea-Bissau');
insert into TLD_Country_Codes values ('GY', 'Guyana');
insert into TLD_Country_Codes values ('HK', 'Hong Kong');
insert into TLD_Country_Codes values ('HM', 'Heard and McDonald Islands');
insert into TLD_Country_Codes values ('HN', 'Honduras');
insert into TLD_Country_Codes values ('HR', 'Croatia (Hrvatska)');
insert into TLD_Country_Codes values ('HT', 'Haiti');
insert into TLD_Country_Codes values ('HU', 'Hungary');
insert into TLD_Country_Codes values ('ID', 'Indonesia');
insert into TLD_Country_Codes values ('IE', 'Ireland');
insert into TLD_Country_Codes values ('IL', 'Israel');
insert into TLD_Country_Codes values ('IN', 'India');
insert into TLD_Country_Codes values ('IO', 'British Indian Ocean Territory');
insert into TLD_Country_Codes values ('IQ', 'Iraq');
insert into TLD_Country_Codes values ('IR', 'Iran');
insert into TLD_Country_Codes values ('IS', 'Iceland');
insert into TLD_Country_Codes values ('IT', 'Italy');
insert into TLD_Country_Codes values ('JM', 'Jamaica');
insert into TLD_Country_Codes values ('JO', 'Jordan');
insert into TLD_Country_Codes values ('JP', 'Japan');
insert into TLD_Country_Codes values ('KE', 'Kenya');
insert into TLD_Country_Codes values ('KG', 'Kyrgyzstan');
insert into TLD_Country_Codes values ('KH', 'Cambodia');
insert into TLD_Country_Codes values ('KI', 'Kiribati');
insert into TLD_Country_Codes values ('KM', 'Comoros');
insert into TLD_Country_Codes values ('KN', 'Saint Kitts and Nevis');
insert into TLD_Country_Codes values ('KP', 'Korea (North)');
insert into TLD_Country_Codes values ('KR', 'Korea (South)');
insert into TLD_Country_Codes values ('KW', 'Kuwait');
insert into TLD_Country_Codes values ('KY', 'Cayman Islands');
insert into TLD_Country_Codes values ('KZ', 'Kazakhstan');
insert into TLD_Country_Codes values ('LA', 'Laos');
insert into TLD_Country_Codes values ('LB', 'Lebanon');
insert into TLD_Country_Codes values ('LC', 'Saint Lucia');
insert into TLD_Country_Codes values ('LI', 'Liechtenstein');
insert into TLD_Country_Codes values ('LK', 'Sri Lanka');
insert into TLD_Country_Codes values ('LR', 'Liberia');
insert into TLD_Country_Codes values ('LS', 'Lesotho');
insert into TLD_Country_Codes values ('LT', 'Lithuania');
insert into TLD_Country_Codes values ('LU', 'Luxembourg');
insert into TLD_Country_Codes values ('LV', 'Latvia');
insert into TLD_Country_Codes values ('LY', 'Libya');
insert into TLD_Country_Codes values ('MA', 'Morocco');
insert into TLD_Country_Codes values ('MC', 'Monaco');
insert into TLD_Country_Codes values ('MD', 'Moldova');
insert into TLD_Country_Codes values ('ME', 'Montenegro');
insert into TLD_Country_Codes values ('MG', 'Madagascar');
insert into TLD_Country_Codes values ('MH', 'Marshall Islands');
insert into TLD_Country_Codes values ('MK', 'Macedonia');
insert into TLD_Country_Codes values ('ML', 'Mali');
insert into TLD_Country_Codes values ('MM', 'Myanmar');
insert into TLD_Country_Codes values ('MN', 'Mongolia');
insert into TLD_Country_Codes values ('MO', 'Macau');
insert into TLD_Country_Codes values ('MP', 'Northern Mariana Islands');
insert into TLD_Country_Codes values ('MQ', 'Martinique');
insert into TLD_Country_Codes values ('MR', 'Mauritania');
insert into TLD_Country_Codes values ('MS', 'Montserrat');
insert into TLD_Country_Codes values ('MT', 'Malta');
insert into TLD_Country_Codes values ('MU', 'Mauritius');
insert into TLD_Country_Codes values ('MV', 'Maldives');
insert into TLD_Country_Codes values ('MW', 'Malawi');
insert into TLD_Country_Codes values ('MX', 'Mexico');
insert into TLD_Country_Codes values ('MY', 'Malaysia');
insert into TLD_Country_Codes values ('MZ', 'Mozambique');
insert into TLD_Country_Codes values ('NA', 'Namibia');
insert into TLD_Country_Codes values ('NC', 'New Caledonia');
insert into TLD_Country_Codes values ('NE', 'Niger');
insert into TLD_Country_Codes values ('NF', 'Norfolk Island');
insert into TLD_Country_Codes values ('NG', 'Nigeria');
insert into TLD_Country_Codes values ('NI', 'Nicaragua');
insert into TLD_Country_Codes values ('NL', 'Netherlands');
insert into TLD_Country_Codes values ('NO', 'Norway');
insert into TLD_Country_Codes values ('NP', 'Nepal');
insert into TLD_Country_Codes values ('NR', 'Nauru');
insert into TLD_Country_Codes values ('NT', 'Neutral Zone');
insert into TLD_Country_Codes values ('NU', 'Niue');
insert into TLD_Country_Codes values ('NZ', 'New Zealand (Aotearoa)');
insert into TLD_Country_Codes values ('OM', 'Oman');
insert into TLD_Country_Codes values ('PA', 'Panama');
insert into TLD_Country_Codes values ('PE', 'Peru');
insert into TLD_Country_Codes values ('PF', 'French Polynesia');
insert into TLD_Country_Codes values ('PG', 'Papua New Guinea');
insert into TLD_Country_Codes values ('PH', 'Philippines');
insert into TLD_Country_Codes values ('PK', 'Pakistan');
insert into TLD_Country_Codes values ('PL', 'Poland');
insert into TLD_Country_Codes values ('PM', 'St. Pierre and Miquelon');
insert into TLD_Country_Codes values ('PN', 'Pitcairn');
insert into TLD_Country_Codes values ('PR', 'Puerto Rico');
insert into TLD_Country_Codes values ('PT', 'Portugal');
insert into TLD_Country_Codes values ('PW', 'Palau');
insert into TLD_Country_Codes values ('PY', 'Paraguay');
insert into TLD_Country_Codes values ('QA', 'Qatar');
insert into TLD_Country_Codes values ('RE', 'Reunion');
insert into TLD_Country_Codes values ('RO', 'Romania');
insert into TLD_Country_Codes values ('RU', 'Russia');
insert into TLD_Country_Codes values ('RW', 'Rwanda');
insert into TLD_Country_Codes values ('SA', 'Saudi Arabia');
insert into TLD_Country_Codes values ('SB', 'Solomon Islands');
insert into TLD_Country_Codes values ('SC', 'Seychelles');
insert into TLD_Country_Codes values ('SD', 'Sudan');
insert into TLD_Country_Codes values ('SE', 'Sweden');
insert into TLD_Country_Codes values ('SG', 'Singapore');
insert into TLD_Country_Codes values ('SH', 'St. Helena');
insert into TLD_Country_Codes values ('SI', 'Slovenia');
insert into TLD_Country_Codes values ('SJ', 'Svalbard and Jan Mayen Islands');
insert into TLD_Country_Codes values ('SK', 'Slovak Republic');
insert into TLD_Country_Codes values ('SL', 'Sierra Leone');
insert into TLD_Country_Codes values ('SM', 'San Marino');
insert into TLD_Country_Codes values ('SN', 'Senegal');
insert into TLD_Country_Codes values ('SO', 'Somalia');
insert into TLD_Country_Codes values ('SR', 'Suriname');
insert into TLD_Country_Codes values ('ST', 'Sao Tome and Principe');
insert into TLD_Country_Codes values ('SU', 'USSR (former)');
insert into TLD_Country_Codes values ('SV', 'El Salvador');
insert into TLD_Country_Codes values ('SY', 'Syria');
insert into TLD_Country_Codes values ('SZ', 'Swaziland');
insert into TLD_Country_Codes values ('TC', 'Turks and Caicos Islands');
insert into TLD_Country_Codes values ('TD', 'Chad');
insert into TLD_Country_Codes values ('TF', 'French Southern Territories');
insert into TLD_Country_Codes values ('TG', 'Togo');
insert into TLD_Country_Codes values ('TH', 'Thailand');
insert into TLD_Country_Codes values ('TJ', 'Tajikistan');
insert into TLD_Country_Codes values ('TK', 'Tokelau');
insert into TLD_Country_Codes values ('TM', 'Turkmenistan');
insert into TLD_Country_Codes values ('TN', 'Tunisia');
insert into TLD_Country_Codes values ('TO', 'Tonga');
insert into TLD_Country_Codes values ('TP', 'East Timor');
insert into TLD_Country_Codes values ('TR', 'Turkey');
insert into TLD_Country_Codes values ('TT', 'Trinidad and Tobago');
insert into TLD_Country_Codes values ('TV', 'Tuvalu');
insert into TLD_Country_Codes values ('TW', 'Taiwan');
insert into TLD_Country_Codes values ('TZ', 'Tanzania');
insert into TLD_Country_Codes values ('UA', 'Ukraine');
insert into TLD_Country_Codes values ('UG', 'Uganda');
insert into TLD_Country_Codes values ('UK', 'United Kingdom');
insert into TLD_Country_Codes values ('UM', 'US Minor Outlying Islands');
insert into TLD_Country_Codes values ('US', 'United States');
insert into TLD_Country_Codes values ('UY', 'Uruguay');
insert into TLD_Country_Codes values ('UZ', 'Uzbekistan');
insert into TLD_Country_Codes values ('VA', 'Vatican City State');
insert into TLD_Country_Codes values ('VC', 'Saint Vincent and the Grenadines');
insert into TLD_Country_Codes values ('VE', 'Venezuela');
insert into TLD_Country_Codes values ('VG', 'Virgin Islands (British)');
insert into TLD_Country_Codes values ('VI', 'Virgin Islands (U.S.)');
insert into TLD_Country_Codes values ('VN', 'Viet Nam');
insert into TLD_Country_Codes values ('VU', 'Vanuatu');
insert into TLD_Country_Codes values ('WF', 'Wallis and Futuna Islands');
insert into TLD_Country_Codes values ('WS', 'Samoa');
insert into TLD_Country_Codes values ('YE', 'Yemen');
insert into TLD_Country_Codes values ('YT', 'Mayotte');
insert into TLD_Country_Codes values ('YU', 'Yugoslavia');
insert into TLD_Country_Codes values ('ZA', 'South Africa');
insert into TLD_Country_Codes values ('ZM', 'Zambia');
insert into TLD_Country_Codes values ('ZR', 'Zaire');
insert into TLD_Country_Codes values ('ZW', 'Zimbabwe');

################################################################################
##
## The following tables and data inserts define a set of keywords and sites
## should be ignored/avoided when crawling the web.  Note, that whenever a site
## has been found to contain one of the ExcludeKeywords, any results from the
## site should be ignored and the site not indexed/stored in the database.
##
## ExcludedSites lists sites that contain many keywords related to CLT, but
## little or no content. These sites were discovered and listed during
## development of the market spider. Note, porn site hits should be
## controlled using content filtering with the firewall software. 
##
## Omar, depending on the scope and your desire to index current society and
## and CLT's, you may want to remove media and social media web pages from
## the ExcludedSites table.  
##
################################################################################

DROP TABLE IF EXISTS ExcludeKeywords;

create table ExcludeKeywords (
  Keyword    varchar(30) NOT NULL,
  ID        int NOT NULL auto increment,

  PRIMARY KEY (ID)
);


DROP TABLE IF EXISTS ExcludedSites;
create table ExcludedSites(
  MainURL    varchar(128) NOT NULL,
  ID        int NOT NULL auto increment,

  primary key (ID)
);
      
 
DROP TABLE IF EXISTS ExcludedSubURLS;
create table ExcludedSubURLS(
  subURL    varchar(128) NOT NULL,
  ID        int NOT NULL auto increment,

  primary key (ID)
);


DROP TABLE IF EXISTS ExcludedURL;
create table ExcludedURL (
    URL            varchar(256) NOT NULL,
    timestamp      datetime DEFAULT NOW(),
    ID        int NOT NULL auto increment,

    primary key (ID)
);


DROP TABLE IF EXISTS contact_messages;
create table contact_messages(
  id int auto_increment primary key,
  name varchar(253) not null,
  email varchar(253) null,
  subject varchar(253) null,
  message varchar(1024) not null,
  date date not null
);

DROP TABLE IF EXISTS ui_info;
create table ui_info(
  id int default '1' not null PRIMARY KEY,
  message varchar(10000) not null
);

#
#  Inserting Default Message for About section
#
insert into ui_info values ( 1, '<p>
Welcome to the CLT database. This library contains links to information related to Cross Laminated Timber, including peer-reviewed journal articles, conference papers and presentations, standards, reports, news notes, projects, manufacturers, suppliers, and more. This database is targeted to anyone interested in learning about or adopting CLT, including architects, engineers, contractors, developers, industry, government, and the public in general. We strive to maintain this database current; however if you think some information is missing, please let us know at <strong>cltdatabase@umn.edu.</strong><br/><br/>
The work upon which this publication is based was funded in whole or in part through a grant awarded by the Wood Education and Resource Center, Northeastern Area State and Private Forestry, U.S. Forest Service.<br/>This institution is an equal opportunity provider
</p>');

insert into ExcludedSubURLS values ('login');
insert into ExcludedSubURLS values ('account');
insert into ExcludedSubURLS values ('huffington');
insert into ExcludedSubURLS values ('aphis.usda.gov');
insert into ExcludedSubURLS values ('wishlist');


#
#  Medical Keywords
#
insert into ExcludeKeywords values ('VIAGRA');
insert into ExcludeKeywords values ('PHARMACY');
insert into ExcludeKeywords values ('PAIN KILLER');
insert into ExcludeKeywords values ('PAIN CLINIC');
insert into ExcludeKeywords values ('STERIOD');
insert into ExcludeKeywords values ('HORMONE');
insert into ExcludeKeywords values ('ALL NATURAL');
insert into ExcludeKeywords values ('RX ');
insert into ExcludeKeywords values ('PAIN MEDS');
insert into ExcludeKeywords values ('DIET');
insert into ExcludeKeywords values ('LOSE WEIGHT');
insert into ExcludeKeywords values ('PHARMA');


#
# Scenic and Tourist Attraction keywords
#
insert into ExcludeKeywords values ('PARKS');
insert into ExcludeKeywords values ('HISTORIC SITE');
insert into ExcludeKeywords values ('TOURISM');
insert into ExcludeKeywords values ('MUSEUM');
insert into ExcludeKeywords values ('FESTIVAL');


#
# Generic and Scam Keywords
#
insert into ExcludeKeywords values ('APPLY ONLINE');
insert into ExcludeKeywords values ('AS SEEN ON TV');
insert into ExcludeKeywords values ('BANKRUPTCY');
insert into ExcludeKeywords values ('DVD');
insert into ExcludeKeywords values ('CONGRATULATIONS');
insert into ExcludeKeywords values ('DEBT');
insert into ExcludeKeywords values ('CREDIT CHECK');
insert into ExcludeKeywords values ('CREDIT BUREAU');
insert into ExcludeKeywords values ('BALDNESS');
insert into ExcludeKeywords values ('CREDITORS');
insert into ExcludeKeywords values ('CASINO');
insert into ExcludeKeywords values ('EASY TERMS');
insert into ExcludeKeywords values ('RISK FREE');
insert into ExcludeKeywords values ('INTEREST RATE');
insert into ExcludeKeywords values ('CALL NOW');
insert into ExcludeKeywords values ('DRASTICALLY REDUCED');      
insert into ExcludeKeywords values ('CANCEL AT ANY TIME');       
insert into ExcludeKeywords values ('REVERSE AGING');
insert into ExcludeKeywords values ('REMOVE WRINKLES');
insert into ExcludeKeywords values ('ERASE WRINKLES');
insert into ExcludeKeywords values ('MEET SINGLE');
insert into ExcludeKeywords values ('DISCRETE');
insert into ExcludeKeywords values ('STOP SNORING');
insert into ExcludeKeywords values ('REFINANCE');
insert into ExcludeKeywords values ('YOU HAVE BEEN SELECTED');


#
# Miscellaneous off-topic keywords
# 
insert into ExcludeKeywords values ('TOY');
insert into ExcludeKeywords values ('NEWSPAPER');
insert into ExcludeKeywords values ('CLASSIC LEARNING');
insert into ExcludeKeywords values ('CHARLOTTE DOUGLAS');
insert into ExcludeKeywords values ('CHARLOTTE INTERNATIONAL');
insert into ExcludeKeywords values ('CHARLOTTE AIRPORT');
insert into ExcludeKeywords values ('SPORTS');
insert into ExcludeKeywords values ('NASCAR');
insert into ExcludeKeywords values ('SHOPPING'); 
insert into ExcludeKeywords values ('CENTRAL LIMIT THEOR');
insert into ExcludeKeywords values ('TICKET');
insert into ExcludeKeywords values ('RADIO');
insert into ExcludeKeywords values ('TELEVISION');
insert into ExcludeKeywords values ('LISTEN');
insert into ExcludeKeywords values ('LIVE');
insert into ExcludeKeywords values ('EMPLOYMENT');
insert into ExcludeKeywords values ('POLICE');
insert into ExcludeKeywords values ('ANIMAL');
insert into ExcludeKeywords values ('SOIL');
# Added 23-April-2020
insert into ExcludeKeywords values ('DRAPES',      default);
insert into ExcludeKeywords values ('DRAPERY',     default);
insert into ExcludeKeywords values ('MOTORCYCLE',  default);
insert into ExcludeKeywords values ('SCOOTER',     default);
insert into ExcludeKeywords values ('PHOTOS',      default);
insert into ExcludeKeywords values ('OPTICS',      default);
insert into ExcludeKeywords values ('PHOTONICS',   default);
insert into ExcludeKeywords values ('FICTION',     default);
insert into ExcludeKeywords values ('FOOD',        default);
insert into ExcludeKeywords values ('NUTRITION',   default);
insert into ExcludeKeywords values ('IMAGINARY',   default);
insert into ExcludeKeywords values ('COMIC',       default);
insert into ExcludeKeywords values ('SURGERY',     default);
insert into ExcludeKeywords values ('BIOMEDICINE', default);
insert into ExcludeKeywords values ('INTERNAL+BIOMEDICINE', default);
insert into ExcludeKeywords values ('LIFE+SCIENCE', default);


insert into ExcludedSites values ('duckduckgo.com');
insert into ExcludedSites values ('duck.co');
insert into ExcludedSites values ('duckduckhack.com');
insert into ExcludedSites values ('google.com');
insert into ExcludedSites values ('googleusercontent.com');
insert into ExcludedSites values ('amazon.com');
insert into ExcludedSites values ('walmart.com');
insert into ExcludedSites values ('metawellness.com');
insert into ExcludedSites values ('npr.org');
insert into ExcludedSites values ('about.com');
insert into ExcludedSites values ('mapquest.com');
insert into ExcludedSites values ('bing.com');
insert into ExcludedSites values ('motherearthnews.com');
insert into ExcludedSites values ('ask.com');
insert into ExcludedSites values ('wow.com');
insert into ExcludedSites values ('webcrawler.com');
insert into ExcludedSites values ('infospace.com');
insert into ExcludedSites values ('info.com');
insert into ExcludedSites values ('dogpile.com');
insert into ExcludedSites values ('smosh.com');
insert into ExcludedSites values ('magelo.com');
insert into ExcludedSites values ('usatoday.com');
insert into ExcludedSites values ('yahoo.com');
insert into ExcludedSites values ('youtube.com');
insert into ExcludedSites values ('wikipedia.org');
insert into ExcludedSites values ('linkedin.com');
insert into ExcludedSites values ('wunderground.com');
insert into ExcludedSites values ('indeed.com');
insert into ExcludedSites values ('nytimes.com');
insert into ExcludedSites values ('craigslist.com');
insert into ExcludedSites values ('justia.com');
insert into ExcludedSites values ('woodmarketsupport.com');
insert into ExcludedSites values ('ehow.com');
insert into ExcludedSites values ('twitter.com');
insert into ExcludedSites values ('allpages.com');
insert into ExcludedSites values ('localguides.com');
insert into ExcludedSites values ('pinterest.com');
insert into ExcludedSites values ('instagram.com');
insert into ExcludedSites values ('ebay.com');
insert into ExcludedSites values ('yelp.com');
insert into ExcludedSites values ('angieslist.com');
insert into ExcludedSites values ('videolike.org');
insert into ExcludedSites values ('foto-mania.org');
insert into ExcludedSites values ('askjot.com');
insert into ExcludedSites values ('careerjet.com');
insert into ExcludedSites values ('wikimapia.com');
insert into ExcludedSites values ('osha.gov');
insert into ExcludedSites values ('dreamstime.com');
insert into ExcludedSites values ('magicyellow.com');
insert into ExcludedSites values ('manta.com');
insert into ExcludedSites values ('when.com');
insert into ExcludedSites values ('foto-mania.org');
insert into ExcludedSites values ('askjot.com');
insert into ExcludedSites values ('careerjet.com');
insert into ExcludedSites values ('dexknows.com');
insert into ExcludedSites values ('kudzu.com');
insert into ExcludedSites values ('osha.gov');
insert into ExcludedSites values ('wn.com');
insert into ExcludedSites values ('yellowusa.com');
insert into ExcludedSites values ('whitepages.com');
insert into ExcludedSites values ('merchantcircle.com');
insert into ExcludedSites values ('academic.ru');
insert into ExcludedSites values ('census.gov');
insert into ExcludedSites values ('sref.info');
insert into ExcludedSites values ('enacademic.com');
insert into ExcludedSites values ('google.co.uk');
insert into ExcludedSites values ('makeitwood.org');
insert into ExcludedSites values ('blogger.com');
insert into ExcludedSites values ('boothster.com');
insert into ExcludedSites values ('shopify.com');
insert into ExcludedSites values ('yellowpages.com');
insert into ExcludedSites values ('t.co');
insert into ExcludedSites values ('wikimedia.org');
insert into ExcludedSites values ('wikimediafoundation.org');
insert into ExcludedSites values ('wiktionary.org');
insert into ExcludedSites values ('cltairport.com');
insert into ExcludedSites values ('poinphoto.com');
insert into ExcludedSites values ('craigslist.org');
insert into ExcludedSites values ('reddit.com');
insert into ExcludedSites values ('yellowpagesgoesgreen.org');
insert into ExcludedSites values ('wowcity.com');
insert into ExcludedSites values ('spreadprivacy.com');
insert into ExcludedSites values ('adobe.com');
insert into ExcludedSites values ('allegiancetech.com');
insert into ExcludedSites values ('flickr.com');
insert into ExcludedSites values ('socialsecurity.gov');
insert into ExcludedSites values ('facebook.com');
insert into ExcludedSites values ('nuance.com');
insert into ExcludedSites values ('apple.com');
insert into ExcludedSites values ('fordaq.com');
insert into ExcludedSites values ('freedictionary.com');
insert into ExcludedSites values ('thefreedictionary.com');
insert into ExcludedSites values ('ftc.gov');
insert into ExcludedSites values ('jobcorps.gov');
insert into ExcludedSites values ('fmc.gov');
insert into ExcludedSites values ('freethesaurus.com');
insert into ExcludedSites values ('thefreelibrary.com');
insert into ExcludedSites values ('pefc.org');
insert into ExcludedSites values ('charlotteobserver.com');
insert into ExcludedSites values ('jwu.edu');
insert into ExcludedSites values ('ama-assn.org'); 
insert into ExcludedSites values ('acronymfinder.com');
insert into ExcludedSites values ('worldplaces.me');
insert into ExcludedSites values ('homedepot.com');
insert into ExcludedSites values ('lowes.com');
insert into ExcludedSites values ('knoxvilletn.gov');
insert into ExcludedSites values ('acronymattic.com');
insert into ExcludedSites values ('foursquare.com';
insert into ExcludedSites values ('barnesandnoble.com');
insert into ExcludedSites values ('converse.com';
insert into ExcludedSites values ('chesapeakelighttackle.com');
insert into ExcludedSites values ('homedepot.ca');
insert into ExcludedSites values ('tumbler.com');
insert into ExcludedSites values ('internetslang.com');
insert into ExcludedSites values ('mediawiki.org');
insert into ExcludedSites values ('nike.com');
insert into ExcludedSites values ('lowes.ca');
insert into ExcludedSites values ('wikidata.org');
insert into ExcludedSites values ('statcounter.com');
insert into ExcludedSites values ('microsoft.com');
insert into ExcludedSites values ('lynda.com');
insert into ExcludedSites values ('proz.com');
insert into ExcludedSites values ('shawfloors.com');
insert into ExcludedSites values ('pergo.com');
insert into ExcludedSites values ('vimeo.com');
insert into ExcludedSites values ('homeadvisor.com');
insert into ExcludedSites values ('scribd.com');
insert into ExcludedSites values ('thaicompanylist.com');
insert into ExcludedSites values ('cltfirewood.com');
insert into ExcludedSites values ('tumblr.com');
insert into ExcludedSites values ('gunsamerica.com');
insert into ExcludedSites values ('zenlaser.com');
insert into ExcludedSites values ('hardwoodfloorscharlotte.com');
insert into ExcludedSites values ('city-data.com');
insert into ExcludedSites values ('thumbtack.com');
insert into ExcludedSites values ('houzz.com');
insert into ExcludedSites values ('inhabitat.com');
insert into ExcludedSites values ('ok.ru');
insert into ExcludedSites values ('musicbanter.com');
insert into ExcludedSites values ('mfg.com');
insert into ExcludedSites values ('huffingtonpost.ca');
insert into ExcludedSites values ('huffingtonpost.com');
insert into ExcludedSites values ('worldplaces.me');
insert into ExcludedSites values ('vividengineering.com');
insert into ExcludedSites values ('lumberliquidators.com');  
insert into ExcludedSites values ('lumberliquidators.ca');  
insert into ExcludedSites values ('wixsite.com');  
insert into ExcludedSites values ('pseudomyxomasurvivor.org');  
insert into ExcludedSites values ('hani.co.kr');  
insert into ExcludedSites values ('instapu.com ');  
insert into ExcludedSites values ('amazon.es');  
insert into ExcludedSites values ('amazon.co.uk');  
insert into ExcludedSites values ('amazon.co.jp');  
insert into ExcludedSites values ('amazon.com.au');  
insert into ExcludedSites values ('amazon.com.br');  
insert into ExcludedSites values ('amazon.com.mx');  
insert into ExcludedSites values ('amazon.it');  
insert into ExcludedSites values ('amazon.ca');  
insert into ExcludedSites values ('amazon.cn');  
insert into ExcludedSites values ('clt.com.my');  
insert into ExcludedSites values ('ihd.de');  
insert into ExcludedSites values ('booking.com');  
insert into ExcludedSites values ('travelocity.com');  
insert into ExcludedSites values ('dblp.org');  
insert into ExcludedSites values ('github.com');  
insert into ExcludedSites values ('shopbot.com');  
insert into ExcludedSites values ('w3.org');  
insert into ExcludedSites values ('wordpress.org');  
insert into ExcludedSites values ('alibaba.com');  
insert into ExcludedSites values ('alibabagroup.com ');  
insert into ExcludedSites values ('archive.org');  
insert into ExcludedSites values ('apache.org');  
insert into ExcludedSites values ('bloomberg.com');  
insert into ExcludedSites values ('surveymonkey.com');  
insert into ExcludedSites values ('eastdane.com');  
insert into ExcludedSites values ('apple.com');  
insert into ExcludedSites values ('acm.org');  
insert into ExcludedSites values ('fujitsu.com');  
insert into ExcludedSites values ('fotolia.com ');  
insert into ExcludedSites values ('gov.uk');  
insert into ExcludedSites values ('lagunatools.com');  
insert into ExcludedSites values ('weinig.com ');  
insert into ExcludedSites values ('kpu.ca);  
insert into ExcludedSites values ('grainger.com');  
insert into ExcludedSites values ('sparkfun.com');  
insert into ExcludedSites values ('wordcamp.org');
insert into ExcludedSites values ('ferrari.com');
insert into ExcludedSites values ('doubleclick.net');
insert into ExcludedSites values ('addthis.com');
insert into ExcludedSites values ('donttrack.us');
insert into ExcludedSites values ('greatercharlotte.biz');
insert into ExcludedSites values ('arxiv.org');
insert into ExcludedSites values ('weinig.co.uk');
insert into ExcludedSites values ('weinig.com.au');
insert into ExcludedSites values ('weinigusa.com');
insert into ExcludedSites values ('weinigasia.com');
insert into ExcludedSites values ('weinig.cn');
insert into ExcludedSites values ('surveymonkey.de');
insert into ExcludedSites values ('surveymonkey.ru');
insert into ExcludedSites values ('pinterest.es');
insert into ExcludedSites values ('pinterest.fr');
insert into ExcludedSites values ('pinterest.nz');
insert into ExcludedSites values ('wikihow.cz');
insert into ExcludedSites values ('wikihow.it');
insert into ExcludedSites values ('wikihow.jp');
insert into ExcludedSites values ('wikihow.vn');
insert into ExcludedSites values ('youtube.be');
insert into ExcludedSites values ('zipcar.com');
insert into ExcludedSites values ('bbpress.org');
insert into ExcludedSites values ('cancer.org');
insert into ExcludedSites values ('cancer.gov');
insert into ExcludedSites values ('cancer.net');
insert into ExcludedSites values ('census.gov');
insert into ExcludedSites values ('buddypress.org');
insert into ExcludedSites values ('charlottefive.com');
insert into ExcludedSites values ('charlotteagenda.com');
insert into ExcludedSites values ('hokiesports.com');
insert into ExcludedSites values ('thebraintumorcharity.org');
insert into ExcludedSites values ('gizmodo.com');
insert into ExcludedSites values ('clt.biz');
insert into ExcludedSites values ('tesla.com');
insert into ExcludedSites values ('the-numbers.com');
insert into ExcludedSites values ('theconversation.com');
insert into ExcludedSites values ('shutterstock.com');
insert into ExcludedSites values ('abb.com');
insert into ExcludedSites values ('google.ca');
insert into ExcludedSites values ('artforum.com');
insert into ExcludedSites values ('lexus.com');
insert into ExcludedSites values ('lexisnexis.com');
insert into ExcludedSites values ('gocomics.com');
insert into ExcludedSites values ('hoobly.com');
insert into ExcludedSites values ('marines.mil');
insert into ExcludedSites values ('mozilla.org');
insert into ExcludedSites values ('charlottechamber.com');
insert into ExcludedSites values ('eventsight.co');
insert into ExcludedSites values ('clttech.com.sg');
insert into ExcludedSites values ('cltsa.com');
insert into ExcludedSites values ('mystarjob.com');

GRANT ALL PRIVILEGES ON cfans_oaespino_crawler.* to SpiderRoot;