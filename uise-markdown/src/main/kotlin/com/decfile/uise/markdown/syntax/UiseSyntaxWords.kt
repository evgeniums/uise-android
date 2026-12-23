/*
 * Copyright 2026 Evgeny Sidorov (decfile.com)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.decfile.uise.markdown.syntax

// Written by tools/syntax/convert.py; do not edit. The words come from QSourceHighlite (MIT), see NOTICE.

internal object UiseSyntaxWords {
    val cpp: Map<String, UiseSyntaxKind> by lazy {
        syntaxWords(
            UiseSyntaxKind.Keyword to
                "_Pragma alignas alignof and and_eq asm bit_and bit_or break case catch co_await " +
                "co_return co_yield compl concept const const_cast consteval constexpr constinit " +
                "continue decltype default define delete do dynamic_cast elif else endif error " +
                "explicit export extern for friend goto if ifdef ifndef include inline line mutable " +
                "new noexcept not not_eq operator or or_eq pragma private protected public register " +
                "reinterpret_cast requires return signal sizeof slot static static_assert static_cast " +
                "switch template this thread_local throw try typedef typeid typename undef using " +
                "volatile warning while xor xor_eq ",
            UiseSyntaxKind.Type to
                "QHash QList QMap QString QVector auto bool char char16_t char32_t char8_t class " +
                "double enum float int int16_t int32_t int64_t int8_t int_fast16_t int_fast32_t " +
                "int_fast64_t int_fast8_t intmax_t intptr_t long namespace short signed size_t ssize_t " +
                "struct uint16_t uint32_t uint64_t uint8_t uint_fast16_t uint_fast32_t uint_fast64_t " +
                "uint_fast8_t uint_least16_t uint_least32_t uint_least64_t uint_least8_t uintmax_t " +
                "uintptr_t union unsigned void wchar_t ",
            UiseSyntaxKind.Literal to
                "NULL false nullptr true ",
            UiseSyntaxKind.Callable to
                "abort abs acos array asin atan atan2 auto_ptr bitset calloc ceil cerr cin clog " +
                "complex cos cosh cout deque endl exit exp fabs floor fmod fprintf fputs free frexp " +
                "fscanf future imaginary initializer_list isalnum isalpha iscntrl isdigit isgraph " +
                "islower isprint ispunct isspace istringstream isupper isxdigit labs ldexp list log " +
                "log10 main malloc map memchr memcmp memcpy memset modf multimap multiset " +
                "ostringstream pow printf putchar puts queue realloc scanf set shared_ptr sin sinh " +
                "snprintf sprintf sqrt sscanf stack std stderr stdin stdout strcat strchr strcmp " +
                "strcpy strcspn string stringstream strlen strncat strncmp strncpy strpbrk strrchr " +
                "strspn strstr tan tanh terminate tolower toupper unique_ptr unordered_map " +
                "unordered_multimap unordered_multiset unordered_set vector vfprintf vprintf vsprintf " +
                "wstring ",
        )
    }

    val python: Map<String, UiseSyntaxKind> by lazy {
        syntaxWords(
            UiseSyntaxKind.Keyword to
                "and as assert async await break class continue def del elif else except exec finally " +
                "for from global if import in is lambda nonlocal not or pass print raise return try " +
                "while with yield ",
            UiseSyntaxKind.Literal to
                "False None True ",
            UiseSyntaxKind.Callable to
                "__import__ abs all any apply ascii basestring bin bool buffer bytearray bytes " +
                "callable chr classmethod cmp coerce compile complex delattr dict dir divmod enumerate " +
                "eval execfile file filter float format frozenset getattr globals hasattr hash help " +
                "hex id input int intern isinstance issubclass iter len list locals long map max " +
                "memoryview min next object oct open ord pow property range raw_input reduce reload " +
                "repr reversed round set setattr slice sorted staticmethod str sum super tuple type " +
                "unichr unicode vars xrange zip ",
        )
    }

    val javascript: Map<String, UiseSyntaxKind> by lazy {
        syntaxWords(
            UiseSyntaxKind.Keyword to
                "as async await break case catch const continue debugger default delete do else export " +
                "finally for from function if import in instanceof let new of return static super " +
                "switch this throw try typeof while with yield ",
            UiseSyntaxKind.Type to
                "boolean byte class double enum float int long short var void ",
            UiseSyntaxKind.Literal to
                "Infinity NaN false null true undefined ",
            UiseSyntaxKind.Callable to
                "Array ArrayBuffer Boolean DataView Date Error EvalError Float32Array Float64Array " +
                "Function Int16Array Int32Array Int8Array InternalError Intl JSON Map Math Number " +
                "Object Promise Proxy RangeError ReferenceError Reflect RegExp Set StopIteration " +
                "String Symbol SyntaxError TypeError URIError Uint16Array Uint32Array Uint8Array " +
                "Uint8ClampedArray WeakMap WeakSet arguments console decodeURI decodeURIComponent " +
                "document encodeURI encodeURIComponent escape eval isFinite isNaN module parseFloat " +
                "parseInt require unescape window ",
        )
    }

    val typescript: Map<String, UiseSyntaxKind> by lazy {
        syntaxWords(
            UiseSyntaxKind.Keyword to
                "abstract as async await break case catch const continue declare default delete do " +
                "else export extends finally for from function get if implements import in instanceof " +
                "let namespace new private protected public return set static super switch this throw " +
                "try type typeof void while with yield ",
            UiseSyntaxKind.Type to
                "class enum var ",
            UiseSyntaxKind.Literal to
                "Infinity NaN false null true undefined ",
            UiseSyntaxKind.Callable to
                "Array ArrayBuffer Boolean DataView Date Error EvalError Float32Array Float64Array " +
                "Function Int16Array Int32Array Int8Array InternalError Intl JSON Math Number Object " +
                "Promise RangeError ReferenceError RegExp StopIteration String SyntaxError TypeError " +
                "URIError Uint16Array Uint32Array Uint8Array Uint8ClampedArray any arguments boolean " +
                "console decodeURI decodeURIComponent document encodeURI encodeURIComponent escape " +
                "eval isFinite isNaN module number parseFloat parseInt require string unescape window ",
        )
    }

    val shell: Map<String, UiseSyntaxKind> by lazy {
        syntaxWords(
            UiseSyntaxKind.Keyword to
                "case do done elif else esac fi for function if in then while ",
            UiseSyntaxKind.Literal to
                "false true ",
            UiseSyntaxKind.Callable to
                "Bash QOwnNotes alias apt autoload bg bind bindkey break builtin bye caller cap cd " +
                "chdir clone command comparguments compcall compctl compdescribe compfilescompgroups " +
                "compquote comptags comptry compvalues continue curl declare dirs disable disown " +
                "docker echo echotc echoti emulatefc enable eval exec exit export fdisk fg flatpak " +
                "float fsck functions gdb getcap getln getopts git go hash help history integer jobs " +
                "kill killall let limit local log logout ls mapfile mkdir mkswap modifiers mount nmcli " +
                "noglob openssl pacman pamac perl php popd printfread printpushd pushln pwd python " +
                "qownnotes readarray readonly rehash return rm sched set setcap setopt shift shopt " +
                "sleep snap snapcraft source stat sudo suspend test timestrap ttyctl type typeset " +
                "ulimit umask unalias unfunction unhash unlimitunsetopt unset vared wait wget whence " +
                "where which yaourt zcompile zformat zftp zle zmodload zparseopts zprof zpty " +
                "zregexparse zsocket zstyle ztcp ",
        )
    }

    val php: Map<String, UiseSyntaxKind> by lazy {
        syntaxWords(
            UiseSyntaxKind.Keyword to
                "COOKIE ENV FILES GET GLOBALS HTTP_RAW_POST_DATA POST REQUEST SERVER SESSION __CLASS__ " +
                "__DIR__ __FILE__ __FUNCTION__ __LINE__ __METHOD__ __NAMESPACE__ abstract and argc " +
                "argv as break case catch clone const continue declare default die do echo else elseif " +
                "empty enddeclare endfor endforeach endif endswitch endwhile eval exception exit final " +
                "finally for foreach global goto http_response_header if include include_once " +
                "instanceof insteadof interface isset list new or parent php_errormsg print private " +
                "protected public require require_once return self static switch throw trait try unset " +
                "use while xor yield ",
            UiseSyntaxKind.Type to
                "array class enum var ",
            UiseSyntaxKind.Literal to
                "false null true ",
        )
    }

    val qml: Map<String, UiseSyntaxKind> by lazy {
        syntaxWords(
            UiseSyntaxKind.Keyword to
                "Array ArrayBuffer Behavior DataView Date Error EvalError Float32Array Float64Array " +
                "Int16Array Int32Array Int8Array InternalError Intl JSON Map Math MouseArea Number " +
                "Object Promise Proxy RangeError ReferenceError Reflect RegExp Set StopIteration " +
                "String Symbol SyntaxError TypeError URIError Uint16Array Uint32Array Uint8Array " +
                "Uint8ClampedArray WeakMap WeakSet arguments console coordinate date decodeURI " +
                "decodeURIComponent default delegate document else encodeURI encodeURIComponent " +
                "enumeration escape eval font function geocircle georectangle geoshape if import int " +
                "isFinite isNaN list matrix4x4 module parent parseFloat parseInt point property " +
                "quaternion readonly real size string unescape var variant vector2d vector3d vector4d " +
                "window ",
            UiseSyntaxKind.Type to
                "Button Component Item ListView Rectangle Text TextInput color url ",
            UiseSyntaxKind.Literal to
                "false true ",
        )
    }

    val rust: Map<String, UiseSyntaxKind> by lazy {
        syntaxWords(
            UiseSyntaxKind.Keyword to
                "Self abstract alignof as assert! assert_eq! assert_ne! async await be bitflags! box " +
                "break bytes! cfg! col! concat! concat_idents! const continue crate debug_assert! " +
                "debug_assert_eq! debug_assert_ne! do dyn else env! extern file! final fn for format! " +
                "format_args! if impl in include_bin! include_str! let line! local_data_key! loop " +
                "macro_rules! match mod module_path! move mut offsetof once option_env! override " +
                "panic! print! println! priv pub pure ref return select! self sizeof static stringify! " +
                "super trait try! type typeof unimplemented! unreachable! unsafe unsized use vec! " +
                "virtual where while write! writeln! yield ",
            UiseSyntaxKind.Type to
                "Box Option Result String Vec bool char enum f32 f64 i128 i16 i32 i64 i8 isize str " +
                "struct u128 u16 u32 u64 u8 union usize ",
            UiseSyntaxKind.Literal to
                "false true ",
        )
    }

    val java: Map<String, UiseSyntaxKind> by lazy {
        syntaxWords(
            UiseSyntaxKind.Keyword to
                "abstract assert break case catch const continue default do else exports extends final " +
                "finally for goto if implements import instanceof interface long module native new " +
                "null open opens package private protected provides public requires return static " +
                "strictfp super switch synchronized this throw throws to transient transitive try uses " +
                "var volatile while with yield ",
            UiseSyntaxKind.Type to
                "boolean byte char class double enum float int short void ",
            UiseSyntaxKind.Literal to
                "false true ",
        )
    }

    val csharp: Map<String, UiseSyntaxKind> by lazy {
        syntaxWords(
            UiseSyntaxKind.Keyword to
                "abstract add alias as ascending async await base break case catch checked const " +
                "continue decimal default define delegate descending do dynamic elif else endif " +
                "endregion error event explicit extern finally fixed for foreach from get global goto " +
                "group if implicit in interface internal into is join let line lock long namespace new " +
                "object operator orderby out override params partial pragma private protected public " +
                "readonly ref region remove return sealed select set sizeof stackalloc static switch " +
                "this throw try typeof unchecked undef unsafe using value virtual volatile warning " +
                "where while yield ",
            UiseSyntaxKind.Type to
                "bool byte char class double enum float int sbyte short string struct uint ulong " +
                "ushort var void ",
            UiseSyntaxKind.Literal to
                "false null true ",
        )
    }

    val go: Map<String, UiseSyntaxKind> by lazy {
        syntaxWords(
            UiseSyntaxKind.Keyword to
                "break case chan const continue default defer else fallthrough for func go if import " +
                "interface package range return select switch to type ",
            UiseSyntaxKind.Type to
                "bool byte complex128 complex64 float32 float64 int int16 int32 int64 int8 map rune " +
                "string struct uint uint16 uint32 uint64 uint8 uintptr var ",
            UiseSyntaxKind.Literal to
                "false iota nil true ",
            UiseSyntaxKind.Callable to
                "append cap close complex copy delete imag len make new panic print println real " +
                "recover ",
        )
    }

    val v: Map<String, UiseSyntaxKind> by lazy {
        syntaxWords(
            UiseSyntaxKind.Keyword to
                "break const continue defer else fn for go goto if import interface none or pub return " +
                "switch type ",
            UiseSyntaxKind.Type to
                "bool byte byteptr f32 f64 i128 i16 i64 i8 int map rune string struct u128 u16 u32 u64 " +
                "voidptr ",
            UiseSyntaxKind.Literal to
                "false true ",
        )
    }

    val sql: Map<String, UiseSyntaxKind> by lazy {
        syntaxWords(
            UiseSyntaxKind.Keyword to
                "ACTION ADD AFTER ALGORITHM ALL ALTER ANALYZE ANY APPLY AS ASC AUTHORIZATION " +
                "AUTO_INCREMENT BACKUP BDB BEGIN BERKELEYDB BIGINT BINARY BIT BLOB BOOL BOOLEAN BREAK " +
                "BROWSE BTREE BULK BY CALL CASCADED CASE CHAIN CHAR CHARACTER CHECKPOINT CLOSE " +
                "CLUSTERED COALESCE COL COLLATE COLUMNS COMMENT COMMITTED COMPUTE CONNECT CONSISTENT " +
                "CONSTRAINT CONTAINSTABLE CONTINUE CONVERT CREATE CROSS CURRENT_DATE CURSOR CYCLE " +
                "DATABASES DATETIME DAY DBCC DEALLOCATE DEC DECIMAL DECLARE DEFAULT DEFINER DELAYED " +
                "DELETE DELIMITERS DENY DESC DESCRIBE DETERMINISTIC DISABLE DISCARD DISK DISTINCT " +
                "DISTINCTROW DISTRIBUTED DO DOUBLE DROP DUMMY DUMPFILE DUPLICATE EACH ELSEIF ENABLE " +
                "ENCLOSED END ENGINE ENUM ERRLVL ERRORS ESCAPED EXCEPT EXECUTE EXISTS EXIT EXPLAIN " +
                "EXTENDED FETCH FIELDS FILE FILLFACTOR FIRST FIXED FLOAT FOLLOWING FOR FORCE FOREIGN " +
                "FREETEXTTABLE FROM FULL FUNCTION GEOMETRYCOLLECTION GLOBAL GOTO GRANT GROUP GUIDCOL " +
                "HANDLER HASH HAVING HOLDLOCK HOUR IDENTITY_INSERT IF IGNORE IMPORT IN INDEX INFILE " +
                "INNER INNODB INOUT INSERT INT INTEGER INTERSECT INTERVAL INTO INVOKER ISOLATION " +
                "ITERATE JOIN KEYS KILL LANGUAGE LAST LEAVE LEFT LEVEL LIMIT LINENO LINES LINESTRING " +
                "LOAD LOCAL LOCK LONGBLOB LOOP MATCHED MEDIUMBLOB MERGE MIDDLEINT MINUTE MODE MODIFIES " +
                "MODIFY MONTH MULTILINESTRING NATIONAL NATURAL NCHAR NEXT NO NONCLUSTERED NULLIF " +
                "NUMERIC OFF OFFSETS ON OPENDATASOURCE OPTIMIZE OPTIONALLY ORDER OUTER OVER PARTIAL " +
                "PARTITION PERCENT PIVOT PLAN POINT POLYGON PRECEDING PRECISION PREPARE PREV PRIMARY " +
                "PRINT PRIVILEGES PROCEDURE PUBLIC PURGE QUERY QUICK RAISERROR READS REAL RECONFIGURE " +
                "REFERENCES RELEASE RENAME REPEATABLE REPLACE REPLICATION REQUIRE RESIGNAL RESTORE " +
                "RESTRICT RETURNS REVOKE RIGHT ROLLBACK ROLLUP ROUTINE ROW ROWCOUNT ROWSET RTREE RULE " +
                "SAVEPOINT SCHEMA SECOND SELECT SERIALIZABLE SESSION_USER SET SETUSER SHARE SHOW " +
                "SHUTDOWN SIMPLE SMALLINT SNAPSHOT SOME SONAME SQL STARTING STATISTICS STATUS STRIPED " +
                "SYSTEM_USER TABLE TABLES TABLESPACE TEMPORARY TERMINATED TEXT TEXTSIZE THEN TIMESTAMP " +
                "TINYBLOB TOP TRANSACTIONS TRIGGER TRUNCATE TSEQUAL TYPES UNBOUNDED UNCOMMITTED " +
                "UNDEFINED UNION UNIQUE UNLOCK UNPIVOT UNSIGNED UPDATETEXT USAGE USE USER USING VALUES " +
                "VARBINARY VIEW WAITFOR WARNINGS WHEN WHERE WHILE WITH WORK WRITETEXT YEAR YING _TIME " +
                "_TIMESTAMP _USER ",
            UiseSyntaxKind.Literal to
                "FALSE NULL TRUE ",
            UiseSyntaxKind.Callable to
                "AVG COUNT FORMAT LCASE LEN MAX MID MIN MOD NOW ROUND SUM UCASE ",
        )
    }

    val json: Map<String, UiseSyntaxKind> by lazy {
        syntaxWords(
            UiseSyntaxKind.Literal to
                "false null true ",
        )
    }

    val css: Map<String, UiseSyntaxKind> by lazy {
        syntaxWords(
            UiseSyntaxKind.Keyword to
                "em important px ",
            UiseSyntaxKind.Type to
                "adjust after align all alternates animation area areas asian attachment auto azimuth " +
                "backface background balance basis before bidi bleed blend border bottom box break " +
                "caps caption caret cells change clear clip collapse color column columns content " +
                "count counter cue cursor decoration delay direction display down duration during east " +
                "elevation empty end family feature fill filter flex float flow font function gap grid " +
                "grow hanging header height hyphens image increment indent index inside isolation " +
                "items iteration justify kerning language last layout left leftimage letter ligatures " +
                "line list margin marker marks max min mix mode name nav normal numeral numeric offset " +
                "opacity order origin orphans outline outset overflow override padding page pause " +
                "perspective pitch place play position property punctuation quotes radius range rate " +
                "repeat reset resize rest rgb richness right row rows rule sans self serif settings " +
                "shadow shrink side size sizing skip slice source space spacing span speak speech " +
                "start state stress stretch style synthesis tab table template text timing top " +
                "transform transition type underline unicode up variant vertical visibility voice " +
                "volume weight white widows width will word wrap x y z ",
        )
    }

    val yaml: Map<String, UiseSyntaxKind> by lazy {
        syntaxWords(
            UiseSyntaxKind.Literal to
                "false null true ",
        )
    }

    val vex: Map<String, UiseSyntaxKind> by lazy {
        syntaxWords(
            UiseSyntaxKind.Keyword to
                "break continue define do else endif for foreach forpoints function gather if ifdef " +
                "ifndef illuminance include pragma return undef while ",
            UiseSyntaxKind.Type to
                "bsdf char color float int integer matrix matrix2 matrix3 matrix4 normal point string " +
                "struct typedef union vector vector2 vector4 void ",
            UiseSyntaxKind.Literal to
                "false null true ",
            UiseSyntaxKind.Callable to
                "Du Dv Dw abs accessframe acos addattrib addattribute adddetailattrib addgroup " +
                "addpoint addpointattrib addprim addprimattrib addvariablename addvertex " +
                "addvertexattrib addvisualizer agentaddclip agentclipcatalog agentclipchannel " +
                "agentcliplength agentclipnames agentclipsample agentclipsamplelocal " +
                "agentclipsamplerate agentclipsampleworld agentcliptimes agentclipweights " +
                "agentcollisionlayer agentcurrentlayer agentlayerbindings agentlayers agentlayershapes " +
                "agentlocaltransform agentlocaltransforms agentrigchildren agentrigfind agentrigparent " +
                "agenttransformcount agenttransformnames agenttransformtolocal agenttransformtoworld " +
                "agentworldtransform agentworldtransforms albedo alphaname ambient anoise append area " +
                "argsort array ashikhmin asin assert_enabled assign atan atan2 atof atoi atten attrib " +
                "attribclass attribsize attribtype attribtypeinfo avg binput blackbody blinn blinnBRDF " +
                "bouncelabel bouncemask bumpmap bumpmapA bumpmapB bumpmapG bumpmapL bumpmapR bumpname " +
                "cbrt ceil ch ch3 ch4 chend chendf chendt chf chi chinput chname chnumchan chp chr " +
                "chramp chrate chs chsraw chstart chstartf chstartt chv cinput ckspline clamp clip " +
                "colormap colorname computenormal concat cone cos cosh cracktransform cross cspline " +
                "ctransform curlnoise curlnoise2d curlxnoise curlxnoise2d cvex_bsdf degrees depthmap " +
                "depthname detail detailattrib detailattribsize detailattribtype detailattribtypeinfo " +
                "detailintrinsic determinant diffuse diffuseBRDF dihedral dimport distance distance2 " +
                "dot dsmpixel eigenvalues endswith environment erf erf_inv erfc error " +
                "eulertoquaternion eval_bsdf exp expand_udim expandpointgroup expandprimgroup " +
                "fastshadow filamentsample file_stat filtershadow filterstep find findattribval " +
                "findattribvalcount finput fit fit01 fit10 fit11 floor flownoise flowpnoise frac " +
                "fresnel fromNDC frontface fuzzify fuzzy_and fuzzy_defuzz_centroid fuzzy_nand " +
                "fuzzy_nor fuzzy_not fuzzy_nxor fuzzy_or fuzzy_xor geoself getattrib getattribute " +
                "getbbox getblurP getbounces getbounds getcomp getcomponents getderiv getfogname " +
                "getglobalraylevel getlight getlightid getlightname getlights getlightscope " +
                "getmaterial getobjectname getphotonlight getpointbbox getprimid getptextureid " +
                "getraylevel getrayweight getsamplestore getscope getsmoothP getspace getuvobjects " +
                "getuvtangents gradient hair hasattrib hasdetailattrib haslight hasplane " +
                "haspointattrib hasprimattrib hasvertexattrib hedge_dstpoint hedge_dstvertex " +
                "hedge_equivcount hedge_isequiv hedge_isprimary hedge_isvalid hedge_next " +
                "hedge_nextequiv hedge_postdstpoint hedge_postdstvertex hedge_presrcpoint " +
                "hedge_presrcvertex hedge_prev hedge_prim hedge_primary hedge_srcpoint hedge_srcvertex " +
                "henyeygreenstein hscript_noise hscript_rand hscript_snoise hscript_sturb hscript_turb " +
                "hsvtorgb iaspect ichname ident idtopoint idtoprim iend iendtime ihasplane import " +
                "ingroup inpointgroup inprimgroup insert instance interpolate intersect intersect_all " +
                "intersect_lights inumplanes invert invertexgroup iplaneindex iplanename iplanesize " +
                "irate irradiance isalpha isbound isconnected isdigit isfinite isfogray isframes isnan " +
                "isotropic israytracing issamples isseconds isshadowray istart istarttime " +
                "isuvrendering isvalidindex isvarying itoa ixres iyres join kspline len length length2 " +
                "lerp lightid limit_sample_space limport lkspline log log10 lookat lspline lstrip " +
                "luminance lumname makebasis maketransform maskname match matchvex_blinn " +
                "matchvex_specular mattrib max mdensity metaimport metamarch metanext metastart " +
                "metaweight min minpos mspace nametopoint nametoprim nbouncetypes nearpoint nearpoints " +
                "neighbour neighbourcount neighbours newgroup newsampler nextsample ninput noise " +
                "noised normal_bsdf normalize normalname npoints npointsgroup nprimitives " +
                "nprimitivesgroup nrandom ntransform nuniqueval nvertices nverticesgroup occlusion " +
                "onoise opdigits opend opfullpath opstart optransform ord osd_facecount osd_firstpatch " +
                "osd_limitsurface osd_limitsurfacevertex osd_patchcount osd_patches outerproduct " +
                "ow_nspace ow_space ow_vspace pack_inttosafefloat pathtrace pcclose pcconvex pcexport " +
                "pcfarthest pcfilter pcfind pcfind_radius pcgenerate pcimport pcimportbyidx3 " +
                "pcimportbyidx4 pcimportbyidxf pcimportbyidxi pcimportbyidxp pcimportbyidxs " +
                "pcimportbyidxv pciterate pcnumfound pcopen pcopenlod pcsampleleaf pcsize pcunshaded " +
                "pcwrite pgfind phong phongBRDF phonglobe photonmap planeindex planename planesize " +
                "pluralize pnoise pointattrib pointattribsize pointattribtype pointattribtypeinfo " +
                "pointedge pointhedge pointhedgenext pointname pointprims pointvertex pointvertices " +
                "polardecomp pop pow prim prim_attribute prim_normal primattrib primattribsize " +
                "primattribtype primattribtypeinfo primhedge primintrinsic primpoint primpoints primuv " +
                "primvertex primvertexcount primvertices print_once printf product ptexture ptlined " +
                "ptransform push qconvert qdistance qinvert qmultiply qrotate quaternion radians rand " +
                "random random_fhash random_ihash random_shash random_sobol rawbumpmap rawbumpmapA " +
                "rawbumpmapB rawbumpmapG rawbumpmapL rawbumpmapR rawcolormap rayhittest rayimport " +
                "re_find re_findall re_match re_replace re_split reflect reflectlight refract " +
                "refractlight relativepath relbbox relpointbbox removegroup removeindex removepoint " +
                "removeprim removevalue renderstate reorder resample_linear resize resolvemissedray " +
                "reverse rgbtohsv rgbtoxyz rint rotate rotate_x_to rstrip sample_bsdf sample_cauchy " +
                "sample_circle_arc sample_circle_edge_uniform sample_circle_slice " +
                "sample_circle_uniform sample_direction_cone sample_direction_uniform sample_discrete " +
                "sample_exponential sample_geometry sample_hemisphere sample_hypersphere_cone " +
                "sample_hypersphere_uniform sample_light sample_lognormal sample_lognormal_by_median " +
                "sample_normal sample_orientation_cone sample_orientation_uniform sample_photon " +
                "sample_sphere_cone sample_sphere_uniform sampledisk scale select " +
                "sensor_panorama_create sensor_panorama_getcolor sensor_panorama_getcone " +
                "sensor_panorama_getdepth sensor_save serialize set setagentclipnames " +
                "setagentcliptimes setagentclipweights setagentcollisionlayer setagentcurrentlayer " +
                "setagentlocaltransform setagentlocaltransforms setagentworldtransform " +
                "setagentworldtransforms setattrib setattribtypeinfo setcomp setcurrentlight " +
                "setdetailattrib setpointattrib setpointgroup setprimattrib setprimgroup " +
                "setprimintrinsic setprimvertex setsamplestore setvertexattrib setvertexgroup " +
                "setvertexpoint shadow shadow_light shadowmap shimport shl shr shrz sign simport sin " +
                "sinh sleep slerp slice slideframe smooth smoothrotation snoise solvecubic solvepoly " +
                "solvequadratic sort specular specularBRDF spline split splitpath sprintf sqrt " +
                "startswith storelightexport strip strlen sum switch swizzle tan tanh tet_adjacent " +
                "tet_faceindex teximport texprintf texture texture3d texture3dBox titlecase toNDC " +
                "tolower toupper trace translate translucent transpose trunc tw_nspace tw_space " +
                "tw_vspace uniqueval unpack_intfromsafefloat unserialize upush uvunwrap variance " +
                "velocityname vertex vertexattrib vertexattribsize vertexattribtype " +
                "vertexattribtypeinfo vertexhedge vertexindex vertexnext vertexpoint vertexprev " +
                "vertexprim vertexprimindex vnoise volume volumegradient volumeindex volumeindexorigin " +
                "volumeindextopos volumeindexv volumepostoindex volumeres volumesample volumesamplev " +
                "vtransform warning wireblinn wirediffuse wnoise wo_nspace wo_space wo_vspace " +
                "writepixel wt_nspace wt_space wt_vspace xnoise xnoised xyzdist xyztorgb ",
        )
    }

    val cmake: Map<String, UiseSyntaxKind> by lazy {
        syntaxWords(
            UiseSyntaxKind.Keyword to
                "ADD_COMPILE_OPTIONS APPLE BORLAND BUILD_SHARED_LIBS CMAKE_ABSOLUTE_DESTINATION_FILES " +
                "CMAKE_APPBUNDLE_PATH CMAKE_AR CMAKE_ARCHIVE_OUTPUT_DIRECTORY CMAKE_ARGC CMAKE_ARGV0 " +
                "CMAKE_AUTOMOC CMAKE_AUTOMOC_MOC_OPTIONS CMAKE_AUTOMOC_RELAXED_MODE CMAKE_AUTORCC " +
                "CMAKE_AUTORCC_OPTIONS CMAKE_AUTOUIC CMAKE_AUTOUIC_OPTIONS " +
                "CMAKE_BACKWARDS_COMPATIBILITY CMAKE_BINARY_DIR CMAKE_BUILD_TOOL CMAKE_BUILD_TYPE " +
                "CMAKE_BUILD_WITH_INSTALL_RPATH CMAKE_CACHEFILE_DIR CMAKE_CACHE_MAJOR_VERSION " +
                "CMAKE_CACHE_MINOR_VERSION CMAKE_CACHE_PATCH_VERSION CMAKE_CFG_INTDIR CMAKE_CL_64 " +
                "CMAKE_COLOR_MAKEFILE CMAKE_COMMAND CMAKE_COMPILER_2005 CMAKE_CONFIGURATION_TYPES " +
                "CMAKE_CROSSCOMPILING CMAKE_CTEST_COMMAND CMAKE_CURRENT_BINARY_DIR " +
                "CMAKE_CURRENT_LIST_DIR CMAKE_CURRENT_LIST_FILE CMAKE_CURRENT_LIST_LINE " +
                "CMAKE_CURRENT_SOURCE_DIR CMAKE_DEBUG_POSTFIX CMAKE_DEBUG_TARGET_PROPERTIES " +
                "CMAKE_DL_LIBS CMAKE_EDIT_COMMAND CMAKE_ERROR_DEPRECATED " +
                "CMAKE_ERROR_ON_ABSOLUTE_INSTALL_DESTINATION CMAKE_EXECUTABLE_SUFFIX " +
                "CMAKE_EXE_LINKER_FLAGS CMAKE_EXTRA_GENERATOR CMAKE_EXTRA_SHARED_LIBRARY_SUFFIXES " +
                "CMAKE_FIND_LIBRARY_PREFIXES CMAKE_FIND_LIBRARY_SUFFIXES CMAKE_FIND_NO_INSTALL_PREFIX " +
                "CMAKE_FIND_PACKAGE_WARN_NO_MODULE CMAKE_FIND_ROOT_PATH " +
                "CMAKE_FIND_ROOT_PATH_MODE_INCLUDE CMAKE_FIND_ROOT_PATH_MODE_LIBRARY " +
                "CMAKE_FIND_ROOT_PATH_MODE_PACKAGE CMAKE_FIND_ROOT_PATH_MODE_PROGRAM " +
                "CMAKE_FRAMEWORK_PATH CMAKE_Fortran_FORMAT CMAKE_Fortran_MODDIR_DEFAULT " +
                "CMAKE_Fortran_MODDIR_FLAG CMAKE_Fortran_MODOUT_FLAG CMAKE_Fortran_MODULE_DIRECTORY " +
                "CMAKE_GENERATOR CMAKE_GENERATOR_TOOLSET CMAKE_GNUtoMS CMAKE_HOME_DIRECTORY " +
                "CMAKE_HOST_APPLE CMAKE_HOST_SYSTEM CMAKE_HOST_SYSTEM_NAME CMAKE_HOST_SYSTEM_PROCESSOR " +
                "CMAKE_HOST_SYSTEM_VERSION CMAKE_HOST_UNIX CMAKE_HOST_WIN32 CMAKE_IGNORE_PATH " +
                "CMAKE_IMPORT_LIBRARY_PREFIX CMAKE_IMPORT_LIBRARY_SUFFIX CMAKE_INCLUDE_CURRENT_DIR " +
                "CMAKE_INCLUDE_CURRENT_DIR_IN_INTERFACE CMAKE_INCLUDE_DIRECTORIES_BEFORE " +
                "CMAKE_INCLUDE_DIRECTORIES_PROJECT_BEFORE CMAKE_INCLUDE_PATH " +
                "CMAKE_INSTALL_DEFAULT_COMPONENT_NAME CMAKE_INSTALL_NAME_DIR CMAKE_INSTALL_PREFIX " +
                "CMAKE_INSTALL_RPATH CMAKE_INSTALL_RPATH_USE_LINK_PATH CMAKE_INTERNAL_PLATFORM_ABI " +
                "CMAKE_JOB_POOL_COMPILE CMAKE_JOB_POOL_LINK CMAKE_LIBRARY_ARCHITECTURE " +
                "CMAKE_LIBRARY_ARCHITECTURE_REGEX CMAKE_LIBRARY_OUTPUT_DIRECTORY CMAKE_LIBRARY_PATH " +
                "CMAKE_LIBRARY_PATH_FLAG CMAKE_LINK_DEF_FILE_FLAG CMAKE_LINK_DEPENDS_NO_SHARED " +
                "CMAKE_LINK_INTERFACE_LIBRARIES CMAKE_LINK_LIBRARY_FILE_FLAG CMAKE_LINK_LIBRARY_FLAG " +
                "CMAKE_LINK_LIBRARY_SUFFIX CMAKE_MACOSX_BUNDLE CMAKE_MACOSX_RPATH CMAKE_MAJOR_VERSION " +
                "CMAKE_MAKE_PROGRAM CMAKE_MFC_FLAG CMAKE_MINIMUM_REQUIRED_VERSION CMAKE_MINOR_VERSION " +
                "CMAKE_MODULE_LINKER_FLAGS CMAKE_MODULE_PATH CMAKE_NOT_USING_CONFIG_FLAGS " +
                "CMAKE_NO_BUILTIN_CHRPATH CMAKE_NO_SYSTEM_FROM_IMPORTED CMAKE_OBJECT_PATH_MAX " +
                "CMAKE_OSX_ARCHITECTURES CMAKE_OSX_DEPLOYMENT_TARGET CMAKE_OSX_SYSROOT " +
                "CMAKE_PARENT_LIST_FILE CMAKE_PATCH_VERSION CMAKE_PDB_OUTPUT_DIRECTORY " +
                "CMAKE_POSITION_INDEPENDENT_CODE CMAKE_PREFIX_PATH CMAKE_PROGRAM_PATH " +
                "CMAKE_PROJECT_NAME CMAKE_RANLIB CMAKE_ROOT CMAKE_RUNTIME_OUTPUT_DIRECTORY " +
                "CMAKE_SCRIPT_MODE_FILE CMAKE_SHARED_LIBRARY_PREFIX CMAKE_SHARED_LIBRARY_SUFFIX " +
                "CMAKE_SHARED_LINKER_FLAGS CMAKE_SHARED_MODULE_PREFIX CMAKE_SHARED_MODULE_SUFFIX " +
                "CMAKE_SIZEOF_VOID_P CMAKE_SKIP_BUILD_RPATH CMAKE_SKIP_INSTALL_ALL_DEPENDENCY " +
                "CMAKE_SKIP_INSTALL_RPATH CMAKE_SKIP_INSTALL_RULES CMAKE_SKIP_RPATH CMAKE_SOURCE_DIR " +
                "CMAKE_STAGING_PREFIX CMAKE_STANDARD_LIBRARIES CMAKE_STATIC_LIBRARY_PREFIX " +
                "CMAKE_STATIC_LIBRARY_SUFFIX CMAKE_STATIC_LINKER_FLAGS CMAKE_SYSROOT CMAKE_SYSTEM " +
                "CMAKE_SYSTEM_IGNORE_PATH CMAKE_SYSTEM_INCLUDE_PATH CMAKE_SYSTEM_LIBRARY_PATH " +
                "CMAKE_SYSTEM_NAME CMAKE_SYSTEM_PREFIX_PATH CMAKE_SYSTEM_PROCESSOR " +
                "CMAKE_SYSTEM_PROGRAM_PATH CMAKE_SYSTEM_VERSION CMAKE_TOOLCHAIN_FILE " +
                "CMAKE_TRY_COMPILE_CONFIGURATION CMAKE_TWEAK_VERSION CMAKE_USER_MAKE_RULES_OVERRIDE " +
                "CMAKE_USE_RELATIVE_PATHS CMAKE_VERBOSE_MAKEFILE CMAKE_VERSION " +
                "CMAKE_VISIBILITY_INLINES_HIDDEN CMAKE_VS_DEVENV_COMMAND " +
                "CMAKE_VS_INTEL_Fortran_PROJECT_VERSION CMAKE_VS_MSBUILD_COMMAND " +
                "CMAKE_VS_MSDEV_COMMAND CMAKE_VS_PLATFORM_TOOLSET CMAKE_WARN_DEPRECATED " +
                "CMAKE_WARN_ON_ABSOLUTE_INSTALL_DESTINATION CMAKE_WIN32_EXECUTABLE " +
                "CMAKE_XCODE_PLATFORM_TOOLSET CPACK_ABSOLUTE_DESTINATION_FILES " +
                "CPACK_COMPONENT_INCLUDE_TOPLEVEL_DIRECTORY " +
                "CPACK_ERROR_ON_ABSOLUTE_INSTALL_DESTINATION CPACK_INCLUDE_TOPLEVEL_DIRECTORY " +
                "CPACK_INSTALL_SCRIPT CPACK_PACKAGING_INSTALL_PREFIX CPACK_SET_DESTDIR " +
                "CPACK_WARN_ON_ABSOLUTE_INSTALL_DESTINATION CYGWIN ENV EXECUTABLE_OUTPUT_PATH " +
                "LIBRARY_OUTPUT_PATH MSVC MSVC10 MSVC11 MSVC12 MSVC60 MSVC70 MSVC71 MSVC80 MSVC90 " +
                "MSVC_IDE MSVC_VERSION PROJECT_BINARY_DIR PROJECT_NAME PROJECT_SOURCE_DIR " +
                "PROJECT_VERSION PROJECT_VERSION_MAJOR PROJECT_VERSION_MINOR PROJECT_VERSION_PATCH " +
                "PROJECT_VERSION_TWEAK UNIX WIN32 XCODE_VERSION add_compile_definitions " +
                "add_compile_options add_custom_command add_custom_target add_definitions " +
                "add_dependencies add_executable add_library add_link_options add_subdirectory " +
                "add_test and aux_source_directory break build_command build_name " +
                "cmake_host_system_information cmake_minimum_required cmake_parse_arguments " +
                "cmake_policy command configure_file continue create_test_sourcelist ctest_build " +
                "ctest_configure ctest_coverage ctest_empty_binary_directory ctest_memcheck " +
                "ctest_read_custom_files ctest_run_script ctest_sleep ctest_start ctest_submit " +
                "ctest_test ctest_update ctest_upload define_property defined else elseif " +
                "enable_language enable_testing endforeach endfunction endif endmacro endwhile equal " +
                "exec_program execute_process exists export export_library_dependencies file find_file " +
                "find_library find_package find_path find_program fltk_wrap_ui foreach function " +
                "get_cmake_property get_directory_property get_filename_component get_property " +
                "get_source_file_property get_target_property get_test_property greater greater_equal " +
                "if in_list include include_directories include_external_msproject include_guard " +
                "include_regular_expression install install_files install_programs install_targets " +
                "is_absolute is_directory is_newer_than is_symlink less less_equal link_directories " +
                "link_libraries list load_cache load_command macro make_directory mark_as_advanced " +
                "matches math message not option or output_required_files policy project " +
                "qt5_use_modules qt5_use_package qt5_wrap_cpp qt_wrap_cpp qt_wrap_ui remove " +
                "remove_definitions return separate_arguments set set_directory_properties " +
                "set_property set_source_files_properties set_target_properties set_tests_properties " +
                "site_name source_group strequal strgreater strgreater_equal string strless " +
                "strless_equal subdir_depends subdirs target target_compile_definitions " +
                "target_compile_features target_compile_options target_include_directories " +
                "target_link_directories target_link_libraries target_link_options target_sources test " +
                "try_compile try_run unset use_mangled_mesa utility_source variable_requires " +
                "variable_watch version_equal version_greater version_greater_equal version_less " +
                "version_less_equal while write_file ",
            UiseSyntaxKind.Literal to
                "FALSE OFF ON TRUE false off on true ",
            UiseSyntaxKind.Callable to
                "ABSTRACT ADDITIONAL_MAKE_CLEAN_FILES ADVANCED ALIASED_TARGET " +
                "ALLOW_DUPLICATE_CUSTOM_TARGETS ARCHIVE_OUTPUT_DIRECTORY ARCHIVE_OUTPUT_NAME " +
                "ATTACHED_FILES ATTACHED_FILES_ON_FAIL AUTOGEN_TARGETS_FOLDER AUTOGEN_TARGET_DEPENDS " +
                "AUTOMOC AUTOMOC_MOC_OPTIONS AUTOMOC_TARGETS_FOLDER AUTORCC AUTORCC_OPTIONS AUTOUIC " +
                "AUTOUIC_OPTIONS BUILD_WITH_INSTALL_RPATH BUNDLE BUNDLE_EXTENSION CACHE_VARIABLES " +
                "CLEAN_NO_CUSTOM CMAKE_CONFIGURE_DEPENDS COMPATIBLE_INTERFACE_BOOL " +
                "COMPATIBLE_INTERFACE_NUMBER_MAX COMPATIBLE_INTERFACE_NUMBER_MIN " +
                "COMPATIBLE_INTERFACE_STRING COMPILE_DEFINITIONS COMPILE_FLAGS COMPILE_OPTIONS COST " +
                "DEBUG_CONFIGURATIONS DEBUG_POSTFIX DEFINE_SYMBOL DEFINITIONS DEPENDS " +
                "DISABLED_FEATURES ECLIPSE_EXTRA_NATURES ENABLED_FEATURES ENABLED_LANGUAGES " +
                "ENABLE_EXPORTS ENVIRONMENT EXCLUDE_FROM_ALL EXCLUDE_FROM_DEFAULT_BUILD EXPORT_NAME " +
                "EXTERNAL_OBJECT EchoString FAIL_REGULAR_EXPRESSION FIND_LIBRARY_USE_LIB64_PATHS " +
                "FIND_LIBRARY_USE_OPENBSD_VERSIONING FOLDER FRAMEWORK Fortran_FORMAT " +
                "Fortran_MODULE_DIRECTORY GENERATED GENERATOR_FILE_NAME GLOBAL_DEPENDS_DEBUG_MODE " +
                "GLOBAL_DEPENDS_NO_CYCLES GNUtoMS HAS_CXX HEADER_FILE_ONLY HELPSTRING " +
                "IMPLICIT_DEPENDS_INCLUDE_TRANSFORM IMPORTED IMPORTED_CONFIGURATIONS IMPORTED_IMPLIB " +
                "IMPORTED_LINK_DEPENDENT_LIBRARIES IMPORTED_LINK_INTERFACE_LANGUAGES " +
                "IMPORTED_LINK_INTERFACE_LIBRARIES IMPORTED_LINK_INTERFACE_MULTIPLICITY " +
                "IMPORTED_LOCATION IMPORTED_NO_SONAME IMPORTED_SONAME IMPORT_PREFIX IMPORT_SUFFIX " +
                "INCLUDE_DIRECTORIES INCLUDE_REGULAR_EXPRESSION INSTALL_NAME_DIR INSTALL_RPATH " +
                "INSTALL_RPATH_USE_LINK_PATH INTERFACE_AUTOUIC_OPTIONS INTERFACE_COMPILE_DEFINITIONS " +
                "INTERFACE_COMPILE_OPTIONS INTERFACE_INCLUDE_DIRECTORIES INTERFACE_LINK_LIBRARIES " +
                "INTERFACE_POSITION_INDEPENDENT_CODE INTERFACE_SYSTEM_INCLUDE_DIRECTORIES " +
                "INTERPROCEDURAL_OPTIMIZATION IN_TRY_COMPILE JOB_POOLS JOB_POOL_COMPILE JOB_POOL_LINK " +
                "KEEP_EXTENSION LABELS LANGUAGE LIBRARY_OUTPUT_DIRECTORY LIBRARY_OUTPUT_NAME " +
                "LINKER_LANGUAGE LINK_DEPENDS LINK_DEPENDS_NO_SHARED LINK_DIRECTORIES LINK_FLAGS " +
                "LINK_INTERFACE_LIBRARIES LINK_INTERFACE_MULTIPLICITY LINK_LIBRARIES " +
                "LINK_SEARCH_END_STATIC LINK_SEARCH_START_STATIC LISTFILE_STACK LOCATION MACOSX_BUNDLE " +
                "MACOSX_BUNDLE_INFO_PLIST MACOSX_FRAMEWORK_INFO_PLIST MACOSX_PACKAGE_LOCATION " +
                "MACOSX_RPATH MACROS MEASUREMENT MODIFIED NAME NO_SONAME NO_SYSTEM_FROM_IMPORTED " +
                "OBJECT_DEPENDS OBJECT_OUTPUTS OSX_ARCHITECTURES OUTPUT_NAME PACKAGES_FOUND " +
                "PACKAGES_NOT_FOUND PARENT_DIRECTORY PASS_REGULAR_EXPRESSION PDB_NAME " +
                "PDB_OUTPUT_DIRECTORY POSITION_INDEPENDENT_CODE POST_INSTALL_SCRIPT " +
                "PREDEFINED_TARGETS_FOLDER PREFIX PRE_INSTALL_SCRIPT PRIVATE_HEADER PROCESSORS " +
                "PROJECT_LABEL PROPERTY PUBLIC_HEADER REPORT_UNDEFINED_PROPERTIES REQUIRED_FILES " +
                "RESOURCE RESOURCE_LOCK RULE_LAUNCH_COMPILE RULE_LAUNCH_CUSTOM RULE_LAUNCH_LINK " +
                "RULE_MESSAGES RUNTIME_OUTPUT_DIRECTORY RUNTIME_OUTPUT_NAME RUN_SERIAL " +
                "SKIP_BUILD_RPATH SKIP_RETURN_CODE SOURCES SOVERSION STATIC_LIBRARY_FLAGS STRINGS " +
                "SUFFIX SYMBOLIC TARGET TARGET_ARCHIVES_MAY_BE_SHARED_LIBS TARGET_SUPPORTS_SHARED_LIBS " +
                "TEST_INCLUDE_FILE TIMEOUT TYPE USE_FOLDERS VALUE VARIABLES VERSION " +
                "VISIBILITY_INLINES_HIDDEN VS_DOTNET_REFERENCES VS_DOTNET_TARGET_FRAMEWORK_VERSION " +
                "VS_GLOBAL_KEYWORD VS_GLOBAL_PROJECT_TYPES VS_GLOBAL_ROOTNAMESPACE VS_KEYWORD " +
                "VS_SCC_AUXPATH VS_SCC_LOCALPATH VS_SCC_PROJECTNAME VS_SCC_PROVIDER " +
                "VS_WINRT_EXTENSIONS VS_WINRT_REFERENCES WILL_FAIL WIN32_EXECUTABLE WORKING_DIRECTORY " +
                "WRAP_EXCLUDE ",
        )
    }

    val make: Map<String, UiseSyntaxKind> by lazy {
        syntaxWords(
            UiseSyntaxKind.Keyword to
                "CFLAGS LIBS PREFIX define else endef endif export ifn?def ifn?eq include override " +
                "private sinclude undefine unexport vpath ",
            UiseSyntaxKind.Type to
                "abspath addsuffix and ar basename call dir error eval file filter find findstring " +
                "firstword flavor foreach guile if info install join lastword load notdir or origin " +
                "patsubst ranlib realpath rm shell sort strip subst suffix value warning wildcard word ",
            UiseSyntaxKind.Literal to
                "false true ",
        )
    }

    val rhai: Map<String, UiseSyntaxKind> by lazy {
        syntaxWords(
            UiseSyntaxKind.Keyword to
                "as async await break case catch const continue default do else export fn for global " +
                "go goto if import in is let loop match module new nil null package private protected " +
                "public return spawn static super switch sync this thread throw try until use void " +
                "while with yield ",
            UiseSyntaxKind.Literal to
                "false true ",
            UiseSyntaxKind.Callable to
                "Fn call curry debug eval is_def_fn is_def_var is_shared print type_of ",
        )
    }

    val lua: Map<String, UiseSyntaxKind> by lazy {
        syntaxWords(
            UiseSyntaxKind.Keyword to
                "_G __add __call __contact __div __eq __index __le __lt __mod __mul __newindex __sub " +
                "__tostring __unm and break do else elseif end for function if in local not or repeat " +
                "require return then until while ",
            UiseSyntaxKind.Literal to
                "false nil true ",
            UiseSyntaxKind.Callable to
                "debug dofile getfenv gethook getinfo getlocal getmetatable getregistry getupvalue " +
                "ipairs load loadfile loadstring next pairs print rawequal rawget rawset select " +
                "setfenv sethook setlocal setmetatable setupvalue tonumber tostring traceback type " +
                "unpack ",
        )
    }

    val asm: Map<String, UiseSyntaxKind> by lazy {
        syntaxWords(
            UiseSyntaxKind.Keyword to
                "aaa aad aam aas adc adcx add addl addpd addps addsd addss addsubpd addsubps adox " +
                "aesdec aesdeclast aesenc aesenclast aesimc aeskeygenassist and andn andnpd andnps " +
                "andpd andps arpl bb0_reset bb1_reset bextr blcfill blci blcic blcmsk blcs blendpd " +
                "blendps blendvpd blendvps blsfill blsi blsic blsmsk blsr bnd bndcl bndcn bndcu bndldx " +
                "bndmk bndmov bndstx bound bsf bsr bswap bt btc btr bts bzhi call cbw cdq cdqe clac " +
                "clc cld clflush clgi cli cltd clts cmc cmova cmovae cmovb cmovbe cmovc cmove cmovg " +
                "cmovge cmovl cmovle cmovna cmovnae cmovnb cmovnbe cmovnc cmovne cmovng cmovnge cmovnl " +
                "cmovnle cmovno cmovnp cmovns cmovnz cmovo cmovp cmovpe cmovpo cmovs cmovz cmp cmpeqpd " +
                "cmpeqps cmpeqsd cmpeqss cmpl cmplepd cmpleps cmplesd cmpless cmpltpd cmpltps cmpltsd " +
                "cmpltss cmpneqpd cmpneqps cmpneqsd cmpneqss cmpnlepd cmpnleps cmpnlesd cmpnless " +
                "cmpnltpd cmpnltps cmpnltsd cmpnltss cmpordpd cmpordps cmpordsd cmpordss cmppd cmpps " +
                "cmpsb cmpsd cmpsq cmpss cmpsw cmpunordpd cmpunordps cmpunordsd cmpunordss cmpxchg " +
                "cmpxchg16b cmpxchg486 cmpxchg8b comisd comiss cpu_read cpu_write cpuid cqo crc32 " +
                "cvtdq2pd cvtdq2ps cvtpd2dq cvtpd2pi cvtpd2ps cvtpi2pd cvtpi2ps cvtps2dq cvtps2pd " +
                "cvtps2pi cvtsd2si cvtsd2ss cvtsi2sd cvtsi2ss cvtss2sd cvtss2si cvttpd2dq cvttpd2pi " +
                "cvttps2dq cvttps2pi cvttsd2si cvttss2si cwd cwde daa das dec div divpd divps divsd " +
                "divss dmint dppd dpps emms enter extractps extrq f2xm1 fabs fadd faddp fbld fbstp " +
                "fchs fclex fcmovb fcmovbe fcmove fcmovnb fcmovnbe fcmovne fcmovnu fcmovu fcom fcomi " +
                "fcomip fcomp fcompp fcos fdecstp fdisi fdiv fdivp fdivr fdivrp femms feni ffree " +
                "ffreep fiadd ficom ficomp fidiv fidivr fild fimul fincstp finit fist fistp fisttp " +
                "fisub fisubr fld fld1 fldcw fldenv fldl2e fldl2t fldlg2 fldln2 fldpi fldz fmul fmulp " +
                "fnclex fndisi fneni fninit fnop fnsave fnstcw fnstenv fnstsw fpatan fprem fprem1 " +
                "fptan frndint frstor fsave fscale fsetpm fsin fsincos fsqrt fst fstcw fstenv fstp " +
                "fstsw fsub fsubp fsubr fsubrp ftst fucom fucomi fucomip fucomp fucompp fwait fxam " +
                "fxch fxrstor fxrstor64 fxsave fxsave64 fxtract fyl2x fyl2xp1 getsec global globl " +
                "haddpd haddps hint_nop hlt hsubpd hsubps ibts icebp idiv idivl idivq imul imull imulq " +
                "in incbin insb insd insertps insertq insw int int01 int03 int1 int3 into invd invept " +
                "invlpg invlpga invpcid invvpid iret iretd iretq iretw ja jae jb jbe jc jcxz je jecxz " +
                "jg jge jl jle jmp jmpe jna jnae jnb jnbe jnc jne jng jnge jnl jnle jno jnp jns jnz jo " +
                "jp jpe jpo jrcxz js jz kandnw kandw kmovw knotw kortestw korw kshiftlw kshiftrw " +
                "kunpckbw kxnorw kxorw lahf lar lddqu ldmxcsr lds lea leal leaq leave les lfence lfs " +
                "lgdt lgs lidt lldt llwpcb lmsw loadall loadall286 lock lodsb lodsd lodsq lodsw loop " +
                "loope loopne loopnz loopz lsl lss ltr lwpins lwpval lzcnt maskmovdqu maskmovq maxpd " +
                "maxps maxsd maxss mfence minpd minps minsd minss monitor montmul mov movapd movaps " +
                "movbe movd movddup movdq2q movdqa movdqu movhlps movhpd movhps movl movlhps movlpd " +
                "movlps movmskpd movmskps movntdq movntdqa movnti movntpd movntps movntq movntsd " +
                "movntss movq movq2dq movsb movsd movshdup movsldup movsq movss movsw movsx movsxd " +
                "movupd movups movzx mpsadbw mul mulpd mulps mulsd mulss mulx mwait neg nobnd nop not " +
                "or orpd orps out outsb outsd outsw pabsb pabsd pabsw packssdw packsswb packusdw " +
                "packuswb paddb paddd paddq paddsb paddsiw paddsw paddusb paddusw paddw palignr pand " +
                "pandn pause paveb pavgb pavgusb pavgw pblendvb pblendw pclmulhqhqdq pclmulhqlqdq " +
                "pclmullqhqdq pclmullqlqdq pclmulqdq pcmpeqb pcmpeqd pcmpeqq pcmpeqw pcmpestri " +
                "pcmpestrm pcmpgtb pcmpgtd pcmpgtq pcmpgtw pcmpistri pcmpistrm pdep pdistib pext " +
                "pextrb pextrd pextrq pextrw pf2id pf2iw pfacc pfadd pfcmpeq pfcmpge pfcmpgt pfmax " +
                "pfmin pfmul pfnacc pfpnacc pfrcp pfrcpit1 pfrcpit2 pfrcpv pfrsqit1 pfrsqrt pfrsqrtv " +
                "pfsub pfsubr phaddd phaddsw phaddw phminposuw phsubd phsubsw phsubw pi2fd pi2fw " +
                "pinsrb pinsrd pinsrq pinsrw pmachriw pmaddubsw pmaddwd pmagw pmaxsb pmaxsd pmaxsw " +
                "pmaxub pmaxud pmaxuw pminsb pminsd pminsw pminub pminud pminuw pmovmskb pmovsxbd " +
                "pmovsxbq pmovsxbw pmovsxdq pmovsxwd pmovsxwq pmovzxbd pmovzxbq pmovzxbw pmovzxdq " +
                "pmovzxwd pmovzxwq pmuldq pmulhriw pmulhrsw pmulhrwa pmulhrwc pmulhuw pmulhw pmulld " +
                "pmullw pmuludq pmvgezb pmvlzb pmvnzb pmvzb pop popa popad popaw popcnt popf popfd " +
                "popfq popfw popq por prefetch prefetchnta prefetcht0 prefetcht1 prefetcht2 prefetchw " +
                "prefetchwt1 psadbw pshufb pshufd pshufhw pshuflw pshufw psignb psignd psignw pslld " +
                "pslldq psllq psllw psrad psraw psrld psrldq psrlq psrlw psubb psubd psubq psubsb " +
                "psubsiw psubsw psubusb psubusw psubw pswapd ptest punpckhbw punpckhdq punpckhqdq " +
                "punpckhwd punpcklbw punpckldq punpcklqdq punpcklwd push pusha pushad pushaw pushf " +
                "pushfd pushfq pushfw pushq pxor rcl rcpps rcpss rcr rdfsbase rdgsbase rdm rdmsr rdpmc " +
                "rdrand rdseed rdshr rdtsc rdtscp rep repe repne repnz repz ret retf retn retq rol ror " +
                "rorx roundpd roundps roundsd roundss rsdc rsldt rsm rsqrtps rsqrtss rsts sahf sal " +
                "salc sall salq sar sarl sarq sarx sbb scasb scasd scasq scasw section seta setae setb " +
                "setbe setcset sete setg setge setl setle setna setnae setnb setnbe setnc setne setng " +
                "setnge setnl setnle setno setnp setns setnz seto setp setpe setpo sets setz sfence " +
                "sgdt sha1msg1 sha1msg2 sha1nexte sha1rnds4 sha256msg1 sha256msg2 sha256rnds2 shl shld " +
                "shll shllq shlx shr shrd shrx shufpd shufps sidt skinit sldt slwpcb smi smint " +
                "smintold smsw sqrtpd sqrtps sqrtsd sqrtss stac stc std stgi sti stmxcsr stosb stosd " +
                "stosq stosw str sub subpd subps subsd subss svdc svldt svts swapgs syscall sysenter " +
                "sysexit sysret t1mskc test testl testq tzcnt tzmsk ucomisd ucomiss ud0 ud1 ud2 ud2a " +
                "ud2b umov unpckhpd unpckhps unpcklpd unpcklps vaddpd vaddps vaddsd vaddss vaddsubpd " +
                "vaddsubps vaesdec vaesdeclast vaesenc vaesenclast vaesimc vaeskeygenassist valignd " +
                "valignq vandnpd vandnps vandpd vandps vblendmpd vblendmps vblendpd vblendps vblendvpd " +
                "vblendvps vbroadcastf128 vbroadcastf32x4 vbroadcastf64x4 vbroadcasti128 " +
                "vbroadcasti32x4 vbroadcasti64x4 vbroadcastsd vbroadcastss vcmpeq_ospd vcmpeq_osps " +
                "vcmpeq_ossd vcmpeq_osss vcmpeq_uqpd vcmpeq_uqps vcmpeq_uqsd vcmpeq_uqss vcmpeq_uspd " +
                "vcmpeq_usps vcmpeq_ussd vcmpeq_usss vcmpeqpd vcmpeqps vcmpeqsd vcmpeqss " +
                "vcmpfalse_oqpd vcmpfalse_oqps vcmpfalse_oqsd vcmpfalse_oqss vcmpfalse_ospd " +
                "vcmpfalse_osps vcmpfalse_ossd vcmpfalse_osss vcmpfalsepd vcmpfalseps vcmpfalsesd " +
                "vcmpfalsess vcmpge_oqpd vcmpge_oqps vcmpge_oqsd vcmpge_oqss vcmpge_ospd vcmpge_osps " +
                "vcmpge_ossd vcmpge_osss vcmpgepd vcmpgeps vcmpgesd vcmpgess vcmpgt_oqpd vcmpgt_oqps " +
                "vcmpgt_oqsd vcmpgt_oqss vcmpgt_ospd vcmpgt_osps vcmpgt_ossd vcmpgt_osss vcmpgtpd " +
                "vcmpgtps vcmpgtsd vcmpgtss vcmple_oqpd vcmple_oqps vcmple_oqsd vcmple_oqss " +
                "vcmple_ospd vcmple_osps vcmple_ossd vcmple_osss vcmplepd vcmpleps vcmplesd vcmpless " +
                "vcmplt_oqpd vcmplt_oqps vcmplt_oqsd vcmplt_oqss vcmplt_ospd vcmplt_osps vcmplt_ossd " +
                "vcmplt_osss vcmpltpd vcmpltps vcmpltsd vcmpltss vcmpneq_oqpd vcmpneq_oqps " +
                "vcmpneq_oqsd vcmpneq_oqss vcmpneq_ospd vcmpneq_osps vcmpneq_ossd vcmpneq_osss " +
                "vcmpneq_uqpd vcmpneq_uqps vcmpneq_uqsd vcmpneq_uqss vcmpneq_uspd vcmpneq_usps " +
                "vcmpneq_ussd vcmpneq_usss vcmpneqpd vcmpneqps vcmpneqsd vcmpneqss vcmpnge_uqpd " +
                "vcmpnge_uqps vcmpnge_uqsd vcmpnge_uqss vcmpnge_uspd vcmpnge_usps vcmpnge_ussd " +
                "vcmpnge_usss vcmpngepd vcmpngeps vcmpngesd vcmpngess vcmpngt_uqpd vcmpngt_uqps " +
                "vcmpngt_uqsd vcmpngt_uqss vcmpngt_uspd vcmpngt_usps vcmpngt_ussd vcmpngt_usss " +
                "vcmpngtpd vcmpngtps vcmpngtsd vcmpngtss vcmpnle_uqpd vcmpnle_uqps vcmpnle_uqsd " +
                "vcmpnle_uqss vcmpnle_uspd vcmpnle_usps vcmpnle_ussd vcmpnle_usss vcmpnlepd vcmpnleps " +
                "vcmpnlesd vcmpnless vcmpnlt_uqpd vcmpnlt_uqps vcmpnlt_uqsd vcmpnlt_uqss vcmpnlt_uspd " +
                "vcmpnlt_usps vcmpnlt_ussd vcmpnlt_usss vcmpnltpd vcmpnltps vcmpnltsd vcmpnltss " +
                "vcmpord_qpd vcmpord_qps vcmpord_qsd vcmpord_qss vcmpord_spd vcmpord_sps vcmpord_ssd " +
                "vcmpord_sss vcmpordpd vcmpordps vcmpordsd vcmpordss vcmppd vcmpps vcmpsd vcmpss " +
                "vcmptrue_uqpd vcmptrue_uqps vcmptrue_uqsd vcmptrue_uqss vcmptrue_uspd vcmptrue_usps " +
                "vcmptrue_ussd vcmptrue_usss vcmptruepd vcmptrueps vcmptruesd vcmptruess vcmpunord_qpd " +
                "vcmpunord_qps vcmpunord_qsd vcmpunord_qss vcmpunord_spd vcmpunord_sps vcmpunord_ssd " +
                "vcmpunord_sss vcmpunordpd vcmpunordps vcmpunordsd vcmpunordss vcomisd vcomiss " +
                "vcompresspd vcompressps vcvtdq2pd vcvtdq2ps vcvtpd2dq vcvtpd2ps vcvtpd2udq vcvtph2ps " +
                "vcvtps2dq vcvtps2pd vcvtps2ph vcvtps2udq vcvtsd2si vcvtsd2ss vcvtsd2usi vcvtsi2sd " +
                "vcvtsi2ss vcvtss2sd vcvtss2si vcvtss2usi vcvttpd2dq vcvttpd2udq vcvttps2dq " +
                "vcvttps2udq vcvttsd2si vcvttsd2usi vcvttss2si vcvttss2usi vcvtudq2pd vcvtudq2ps " +
                "vcvtusi2sd vcvtusi2ss vdivpd vdivps vdivsd vdivss vdppd vdpps verr verw vexp2pd " +
                "vexp2ps vexpandpd vexpandps vextractf128 vextractf32x4 vextractf64x4 vextracti128 " +
                "vextracti32x4 vextracti64x4 vextractps vfixupimmpd vfixupimmps vfixupimmsd " +
                "vfixupimmss vfmadd123pd vfmadd123ps vfmadd123sd vfmadd123ss vfmadd132pd vfmadd132ps " +
                "vfmadd132sd vfmadd132ss vfmadd213pd vfmadd213ps vfmadd213sd vfmadd213ss vfmadd231pd " +
                "vfmadd231ps vfmadd231sd vfmadd231ss vfmadd312pd vfmadd312ps vfmadd312sd vfmadd312ss " +
                "vfmadd321pd vfmadd321ps vfmadd321sd vfmadd321ss vfmaddpd vfmaddps vfmaddsd vfmaddss " +
                "vfmaddsub123pd vfmaddsub123ps vfmaddsub132pd vfmaddsub132ps vfmaddsub213pd " +
                "vfmaddsub213ps vfmaddsub231pd vfmaddsub231ps vfmaddsub312pd vfmaddsub312ps " +
                "vfmaddsub321pd vfmaddsub321ps vfmaddsubpd vfmaddsubps vfmsub123pd vfmsub123ps " +
                "vfmsub123sd vfmsub123ss vfmsub132pd vfmsub132ps vfmsub132sd vfmsub132ss vfmsub213pd " +
                "vfmsub213ps vfmsub213sd vfmsub213ss vfmsub231pd vfmsub231ps vfmsub231sd vfmsub231ss " +
                "vfmsub312pd vfmsub312ps vfmsub312sd vfmsub312ss vfmsub321pd vfmsub321ps vfmsub321sd " +
                "vfmsub321ss vfmsubadd123pd vfmsubadd123ps vfmsubadd132pd vfmsubadd132ps " +
                "vfmsubadd213pd vfmsubadd213ps vfmsubadd231pd vfmsubadd231ps vfmsubadd312pd " +
                "vfmsubadd312ps vfmsubadd321pd vfmsubadd321ps vfmsubaddpd vfmsubaddps vfmsubpd " +
                "vfmsubps vfmsubsd vfmsubss vfnmadd123pd vfnmadd123ps vfnmadd123sd vfnmadd123ss " +
                "vfnmadd132pd vfnmadd132ps vfnmadd132sd vfnmadd132ss vfnmadd213pd vfnmadd213ps " +
                "vfnmadd213sd vfnmadd213ss vfnmadd231pd vfnmadd231ps vfnmadd231sd vfnmadd231ss " +
                "vfnmadd312pd vfnmadd312ps vfnmadd312sd vfnmadd312ss vfnmadd321pd vfnmadd321ps " +
                "vfnmadd321sd vfnmadd321ss vfnmaddpd vfnmaddps vfnmaddsd vfnmaddss vfnmsub123pd " +
                "vfnmsub123ps vfnmsub123sd vfnmsub123ss vfnmsub132pd vfnmsub132ps vfnmsub132sd " +
                "vfnmsub132ss vfnmsub213pd vfnmsub213ps vfnmsub213sd vfnmsub213ss vfnmsub231pd " +
                "vfnmsub231ps vfnmsub231sd vfnmsub231ss vfnmsub312pd vfnmsub312ps vfnmsub312sd " +
                "vfnmsub312ss vfnmsub321pd vfnmsub321ps vfnmsub321sd vfnmsub321ss vfnmsubpd vfnmsubps " +
                "vfnmsubsd vfnmsubss vfrczpd vfrczps vfrczsd vfrczss vgatherdpd vgatherdps " +
                "vgatherpf0dpd vgatherpf0dps vgatherpf0qpd vgatherpf0qps vgatherpf1dpd vgatherpf1dps " +
                "vgatherpf1qpd vgatherpf1qps vgatherqpd vgatherqps vgetexppd vgetexpps vgetexpsd " +
                "vgetexpss vgetmantpd vgetmantps vgetmantsd vgetmantss vhaddpd vhaddps vhsubpd vhsubps " +
                "vinsertf128 vinsertf32x4 vinsertf64x4 vinserti128 vinserti32x4 vinserti64x4 vinsertps " +
                "vlddqu vldmxcsr vldqqu vmaskmovdqu vmaskmovpd vmaskmovps vmaxpd vmaxps vmaxsd vmaxss " +
                "vmcall vmclear vmfunc vminpd vminps vminsd vminss vmlaunch vmload vmmcall vmovapd " +
                "vmovaps vmovd vmovddup vmovdqa vmovdqa32 vmovdqa64 vmovdqu vmovdqu32 vmovdqu64 " +
                "vmovhlps vmovhpd vmovhps vmovlhps vmovlpd vmovlps vmovmskpd vmovmskps vmovntdq " +
                "vmovntdqa vmovntpd vmovntps vmovntqq vmovq vmovqqa vmovqqu vmovsd vmovshdup vmovsldup " +
                "vmovss vmovupd vmovups vmpsadbw vmptrld vmptrst vmread vmresume vmrun vmsave vmulpd " +
                "vmulps vmulsd vmulss vmwrite vmxoff vmxon vorpd vorps vpabsb vpabsd vpabsq vpabsw " +
                "vpackssdw vpacksswb vpackusdw vpackuswb vpaddb vpaddd vpaddq vpaddsb vpaddsw vpaddusb " +
                "vpaddusw vpaddw vpalignr vpand vpandd vpandn vpandnd vpandnq vpandq vpavgb vpavgw " +
                "vpblendd vpblendmd vpblendmq vpblendvb vpblendw vpbroadcastb vpbroadcastd " +
                "vpbroadcastmb2q vpbroadcastmw2d vpbroadcastq vpbroadcastw vpclmulhqhqdq vpclmulhqlqdq " +
                "vpclmullqhqdq vpclmullqlqdq vpclmulqdq vpcmov vpcmpd vpcmpeqb vpcmpeqd vpcmpeqq " +
                "vpcmpequd vpcmpequq vpcmpeqw vpcmpestri vpcmpestrm vpcmpgtb vpcmpgtd vpcmpgtq " +
                "vpcmpgtw vpcmpistri vpcmpistrm vpcmpled vpcmpleq vpcmpleud vpcmpleuq vpcmpltd " +
                "vpcmpltq vpcmpltud vpcmpltuq vpcmpneqd vpcmpneqq vpcmpnequd vpcmpnequq vpcmpnled " +
                "vpcmpnleq vpcmpnleud vpcmpnleuq vpcmpnltd vpcmpnltq vpcmpnltud vpcmpnltuq vpcmpq " +
                "vpcmpud vpcmpuq vpcomb vpcomd vpcompressd vpcompressq vpcomq vpcomub vpcomud vpcomuq " +
                "vpcomuw vpcomw vpconflictd vpconflictq vperm2f128 vperm2i128 vpermd vpermi2d " +
                "vpermi2pd vpermi2ps vpermi2q vpermilpd vpermilps vpermpd vpermps vpermq vpermt2d " +
                "vpermt2pd vpermt2ps vpermt2q vpexpandd vpexpandq vpextrb vpextrd vpextrq vpextrw " +
                "vpgatherdd vpgatherdq vpgatherqd vpgatherqq vphaddbd vphaddbq vphaddbw vphaddd " +
                "vphadddq vphaddsw vphaddubd vphaddubq vphaddubw vphaddudq vphadduwd vphadduwq vphaddw " +
                "vphaddwd vphaddwq vphminposuw vphsubbw vphsubd vphsubdq vphsubsw vphsubw vphsubwd " +
                "vpinsrb vpinsrd vpinsrq vpinsrw vplzcntd vplzcntq vpmacsdd vpmacsdqh vpmacsdql " +
                "vpmacssdd vpmacssdqh vpmacssdql vpmacsswd vpmacssww vpmacswd vpmacsww vpmadcsswd " +
                "vpmadcswd vpmaddubsw vpmaddwd vpmaskmovd vpmaskmovq vpmaxsb vpmaxsd vpmaxsq vpmaxsw " +
                "vpmaxub vpmaxud vpmaxuq vpmaxuw vpminsb vpminsd vpminsq vpminsw vpminub vpminud " +
                "vpminuq vpminuw vpmovdb vpmovdw vpmovmskb vpmovqb vpmovqd vpmovqw vpmovsdb vpmovsdw " +
                "vpmovsqb vpmovsqd vpmovsqw vpmovsxbd vpmovsxbq vpmovsxbw vpmovsxdq vpmovsxwd " +
                "vpmovsxwq vpmovusdb vpmovusdw vpmovusqb vpmovusqd vpmovusqw vpmovzxbd vpmovzxbq " +
                "vpmovzxbw vpmovzxdq vpmovzxwd vpmovzxwq vpmuldq vpmulhrsw vpmulhuw vpmulhw vpmulld " +
                "vpmullw vpmuludq vpor vpord vporq vpperm vprold vprolq vprolvd vprolvq vprord vprorq " +
                "vprorvd vprorvq vprotb vprotd vprotq vprotw vpsadbw vpscatterdd vpscatterdq " +
                "vpscatterqd vpscatterqq vpshab vpshad vpshaq vpshaw vpshlb vpshld vpshlq vpshlw " +
                "vpshufb vpshufd vpshufhw vpshuflw vpsignb vpsignd vpsignw vpslld vpslldq vpsllq " +
                "vpsllvd vpsllvq vpsllw vpsrad vpsraq vpsravd vpsravq vpsraw vpsrld vpsrldq vpsrlq " +
                "vpsrlvd vpsrlvq vpsrlw vpsubb vpsubd vpsubq vpsubsb vpsubsw vpsubusb vpsubusw vpsubw " +
                "vpternlogd vpternlogq vptest vptestmd vptestmq vptestnmd vptestnmq vpunpckhbw " +
                "vpunpckhdq vpunpckhqdq vpunpckhwd vpunpcklbw vpunpckldq vpunpcklqdq vpunpcklwd vpxor " +
                "vpxord vpxorq vrcp14pd vrcp14ps vrcp14sd vrcp14ss vrcp28pd vrcp28ps vrcp28sd vrcp28ss " +
                "vrcpps vrcpss vrndscalepd vrndscaleps vrndscalesd vrndscaless vroundpd vroundps " +
                "vroundsd vroundss vrsqrt14pd vrsqrt14ps vrsqrt14sd vrsqrt14ss vrsqrt28pd vrsqrt28ps " +
                "vrsqrt28sd vrsqrt28ss vrsqrtps vrsqrtss vscalefpd vscalefps vscalefsd vscalefss " +
                "vscatterdpd vscatterdps vscatterpf0dpd vscatterpf0dps vscatterpf0qpd vscatterpf0qps " +
                "vscatterpf1dpd vscatterpf1dps vscatterpf1qpd vscatterpf1qps vscatterqpd vscatterqps " +
                "vshuff32x4 vshuff64x2 vshufi32x4 vshufi64x2 vshufpd vshufps vsqrtpd vsqrtps vsqrtsd " +
                "vsqrtss vstmxcsr vsubpd vsubps vsubsd vsubss vtestpd vtestps vucomisd vucomiss " +
                "vunpckhpd vunpckhps vunpcklpd vunpcklps vxorpd vxorps vzeroall vzeroupper wbinvd " +
                "wrfsbase wrgsbase wrmsr wrshr xabort xadd xaquire xbegin xbts xchg xcryptcbc " +
                "xcryptcfb xcryptctr xcryptecb xcryptofb xend xgetbv xlat xlatb xor xorpd xorps " +
                "xrelease xrstor xrstor64 xsave xsave64 xsaveopt xsaveopt64 xsetbv xsha1 xsha256 " +
                "xstore xtest ",
            UiseSyntaxKind.Type to
                "a32 abs ah al bh bin bl bnd0 bnd1 bnd2 bnd3 bp bpl bx byte ch cl cr0 cr1 cr2 cr3 cr4 " +
                "cr8 cx db dd ddq dh di dil dl do dq dr0 dr1 dr2 dr3 dr8 ds dt dw dword dx dy dz eax " +
                "ebp ebx ecx edi edx eip equ es esi esp far fs gs inc ip k0 k1 k2 k3 k4 k5 k6 k7 mm0 " +
                "mm1 mm2 mm3 mm4 mm5 mm6 mm7 near nosplit ptr qword r0 r0b r0d r0h r0l r0w r1 r10 r10b " +
                "r10d r10l r10w r11 r11b r11d r11l r11w r12 r12b r12d r12l r12w r13 r13b r13d r13l " +
                "r13w r14 r14b r14d r14l r14w r15 r15b r15d r15l r15w r1b r1d r1h r1l r1w r2 r2b r2d " +
                "r2h r2l r2w r3 r3b r3d r3h r3l r3w r4 r4b r4d r4l r4w r5 r5b r5d r5l r5w r6 r6b r6d " +
                "r6l r6w r7 r7b r7d r7l r7w r8 r8b r8d r8l r8w r9 r9b r9d r9l r9w rax rbp rbx rcx rdi " +
                "rdx rel resb resd resdq reso resq rest resw resy resz rip rsi rsp seg si sil sp spl " +
                "ss st0 st1 st2 st3 st4 st5 st6 st7 strict times tr3 tr4 tr5 tr6 tr7 word wrt xmm0 " +
                "xmm1 xmm10 xmm11 xmm12 xmm13 xmm14 xmm15 xmm16 xmm17 xmm18 xmm19 xmm2 xmm20 xmm21 " +
                "xmm22 xmm23 xmm24 xmm25 xmm26 xmm27 xmm28 xmm29 xmm3 xmm30 xmm31 xmm4 xmm5 xmm6 xmm7 " +
                "xmm8 xmm9 ymm0 ymm1 ymm10 ymm11 ymm12 ymm13 ymm14 ymm15 ymm16 ymm17 ymm18 ymm19 ymm2 " +
                "ymm20 ymm21 ymm22 ymm23 ymm24 ymm25 ymm26 ymm27 ymm28 ymm29 ymm3 ymm30 ymm31 ymm4 " +
                "ymm5 ymm6 ymm7 ymm8 ymm9 zmm0 zmm1 zmm10 zmm11 zmm12 zmm13 zmm14 zmm15 zmm16 zmm17 " +
                "zmm18 zmm19 zmm2 zmm20 zmm21 zmm22 zmm23 zmm24 zmm25 zmm26 zmm27 zmm28 zmm29 zmm3 " +
                "zmm30 zmm31 zmm4 zmm5 zmm6 zmm7 zmm8 zmm9 ",
            UiseSyntaxKind.Callable to
                "bss code data text ",
        )
    }
}
