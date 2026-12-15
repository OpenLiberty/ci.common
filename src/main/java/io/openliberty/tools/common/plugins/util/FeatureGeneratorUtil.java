/**
 * (C) Copyright IBM Corporation 2021, 2026
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.openliberty.tools.common.plugins.util;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.openliberty.tools.common.plugins.config.ServerConfigDocument;

public abstract class FeatureGeneratorUtil {

    public static final String FEATURE_GEN_MAVEN_GROUP_ID = "com.ibm.websphere.appmod.tools";
    public static final String FEATURE_GEN_MAVEN_ARTIFACT_ID = "feature-gen";
    public static final String FEATURE_GEN_MAVEN_TYPE = "jar";
    public static final String FEATURE_GEN_MAVEN_VERSION = "[0.0.1-SNAPSHOT,)"; // use the specified version or later

    // The coordinates to use for Open Liberty versions 25.0.0.7 and up
    public static final String OL_FEATURELIST_GROUP_ID = "io.openliberty.features";
    public static final String OL_FEATURELIST_ARTIFACT_ID = "open_liberty_featurelist";
    public static final String OL_FEATURELIST_TYPE = "xml";
    // the version number is generated at the point of use
    // The following key is used when passing the feature list file to the generator
    public static final String OL_FEATURELIST_KEY = "openLiberty";

    // The coordinates to use for WebSphere Liberty versions describe three different
    // batches. Version 25.0.0.7 and earlier are the first batch. Version 25.0.0.8 through
    // to 25.0.0.12 are the second batch. The last batch is versions 26.0.0.1 and onward.
    // Maven coordinates for batch 1
    public static final String WS_FEATURE_LIST_VERSION_BATCH1 = "25.0.0.7";
    public static final String WS_FEATURELIST_GROUP_ID_BATCH1 = "io.openliberty.features";
    public static final String WS_BASE_FEATURE_LIST_ARTIFACT_ID_BATCH1 = "websphere_liberty_base__featurelist";
    public static final String WS_CORE_FEATURE_LIST_ARTIFACT_ID_BATCH1 = "websphere_liberty_core__featurelist";
    // Maven coordinates for batch 2
    //public static final String WS_FEATURE_LIST_VERSION_BATCH2 = versions between batches 1 and 3
    public static final String WS_FEATURELIST_GROUP_ID_BATCH2 = "com.ibm.websphere.appserver.features";
    public static final String WS_BASE_FEATURE_LIST_ARTIFACT_ID_BATCH2 = WS_BASE_FEATURE_LIST_ARTIFACT_ID_BATCH1;
    public static final String WS_CORE_FEATURE_LIST_ARTIFACT_ID_BATCH2 = WS_CORE_FEATURE_LIST_ARTIFACT_ID_BATCH1;
    // Maven coordinates for batch 3
    public static final String WS_FEATURE_LIST_VERSION_BATCH3 = "26.0.0.1";
    public static final String WS_FEATURELIST_GROUP_ID_BATCH3 = WS_FEATURELIST_GROUP_ID_BATCH2;
    public static final String WS_BASE_FEATURE_LIST_ARTIFACT_ID_BATCH3 = "websphere_liberty_base_featurelist";
    public static final String WS_CORE_FEATURE_LIST_ARTIFACT_ID_BATCH3 = "websphere_liberty_core_featurelist";
    // The remaining coordinate is the same for all three
    public static final String WS_FEATURELIST_TYPE = "xml";
    // The following keys are used when passing the feature list files to the generator
    public static final String WSBASE_FEATURELIST_KEY = "liberty";
    public static final String WSCORE_FEATURELIST_KEY = "libertyCore";

    public static final String GENERATED_FEATURES_FILE_NAME = "generated-features.xml";
    public static final String GENERATED_FEATURES_DIR_PATH = "configDropins/overrides/";
    public static final String GENERATED_FEATURES_FILE_PATH = GENERATED_FEATURES_DIR_PATH + GENERATED_FEATURES_FILE_NAME;
    public static final String GENERATED_FEATURES_TEMP_DIR = ".libertyFeatures";
    public static final String GENERATED_FEATURES_TEMP_PATH = GENERATED_FEATURES_TEMP_DIR + File.separator + GENERATED_FEATURES_FILE_PATH;
    public static final String FEATURE_GEN_LOG_LOCATION = "feature-gen";
    // Liberty apps that are supported by the feature-gen jar
    public static final Set<String> FEATURE_GEN_APP_TYPES = Set.of(
            ".war", ".war.xml",
            ".ear", ".ear.xml",
            ".jar",
            ".rar",
            ".zip",
            ".cba",
            ".eba");
    // Liberty app that is not supported by the feature-gen jar
    public static final String FEATURE_GEN_UNSUP_TYPE = ".esa";
    private static final String FEATURE_MODIFIED_EXCEPTION = "com.ibm.websphere.binary.cmdline.exceptions.RequiredFeatureModifiedException";
    private static final String FEATURE_CONFLICT_EXCEPTION = "com.ibm.websphere.binary.cmdline.exceptions.FeatureConflictException";
    private static final String PROVIDED_FEATURE_EXCEPTION = "com.ibm.websphere.binary.cmdline.exceptions.ProvidedFeatureConflictException";
    private static final String FEATURE_NOT_AVAILABLE_EXCEPTION = "com.ibm.websphere.binary.cmdline.exceptions.FeatureNotAvailableAtRequestedLevelException";
    private static final String ILLEGAL_TARGET_EXCEPTION = "com.ibm.websphere.binary.cmdline.exceptions.IllegalTargetException";
    private static final String ILLEGAL_TARGET_COMBINATION_EXCEPTION = "com.ibm.websphere.binary.cmdline.exceptions.IllegalTargetCombinationException";
    private static final String VERSIONLESS_FEATURE_EXCEPTION = "com.ibm.websphere.binary.cmdline.exceptions.VersionlessFeatureException";
    public static final String FEATURE_GEN_CONFLICT_MESSAGE1 = "A working set of features could not be generated due to conflicts " +
            "between configured features and the application's API usage: %s. Review and update your server configuration and " +
            "application to ensure they are not using conflicting features and APIs from different levels of MicroProfile, " +
            "Java EE, or Jakarta EE. Refer to the following set of suggested features for guidance: %s.";
    public static final String FEATURE_GEN_CONFLICT_MESSAGE2 = "A working set of features could not be generated due to conflicts " +
            "between configured features: %s. Review and update your server configuration to ensure it is not using conflicting " +
            "features from different levels of MicroProfile, Java EE, or Jakarta EE. Refer to the following set of " +
            "suggested features for guidance: %s.";
    public static final String FEATURE_GEN_CONFLICT_MESSAGE3 = "A working set of features could not be generated due to conflicts " +
            "in the application's API usage: %s. Review and update your application to ensure it is not using conflicting APIs " +
            "from different levels of MicroProfile, Java EE, or Jakarta EE.";
    public static final String FEATURE_GEN_CONFLICT_MESSAGE4 = "[None available]"; // format should match JVM Set.toString()
    public static final String FEATURE_GEN_CONFLICT_MESSAGE5 = "A working set of features could not be generated due to conflicts " +
            "in the required features: %s and required levels of MicroProfile: %s, Java EE or Jakarta EE: %s. Review and update your application to ensure it " +
            "is using the correct levels of MicroProfile, Java EE, or Jakarta EE, or consider removing the following set of features: %s.";
    public static final String FEATURE_GEN_INVALID_MP_MESSAGE = "The MicroProfile version number %s specified in the build file " +
            "is not supported for feature generation.";
    public static final String FEATURE_GEN_INVALID_EE_MESSAGE = "The Java EE or Jakarta EE version number %s specified in the build file " +
            "is not supported for feature generation.";
    public static final String FEATURE_GEN_INVALID_EEMPARG_MESSAGE = "Either the Java EE or Jakarta EE version number or the MicroProfile version number specified in the build file " +
            "is not supported for feature generation."; // We need to be prepared for this situation from the feature generator.
    public static final String FEATURE_GEN_INVALID_COMBO_MESSAGE = "The Java EE or Jakarta EE version number %s specified in the build file " +
            "in combination with the MicroProfile version number %s specified in the build file " +
            "is not supported for feature generation.";

    // Strings recognized by the feature generator arguments for Java/Jakarta EE and MicroProfile
    // Valid ee6, ee7, ee8, ee9 and so on
    public static final String FEATURE_GEN_EE_PREFIX = "ee";
    // Valid mp1, mp1.2, mp1.3 and so on
    public static final String FEATURE_GEN_MP_PREFIX = "mp";

    public abstract void debug(String message);
    public abstract void debug(String message, Throwable e);
    public abstract void error(String message);
    public abstract void warn(String message);
    public abstract void info(String message);
    public abstract boolean isDebugEnabled();

    // The jar file containing the feature generator code
    private File featureGenJar;
    private URLClassLoader featureGenClassLoader = null;
    private Class featureGenClass = null;
    private Method featureGenMethod = null;

    public FeatureGeneratorUtil(File featureGen) {
        this.featureGenJar = featureGen;
    }

    /**
     * Call the feature generator to generate a list of Liberty features to run an application. It will scan the
     * classFiles parameter or scan all the classes in the allClassesDirectories parameter depending on the
     * optimize parameter. The currentFeatureSet parameter indicates the starting list of features and all the
     * generated features will be compatible. The generated features will also be compatible with the indicated
     * versions of Java EE or Jakarta EE and MicroProfile.
     * 
     * @param currentFeatureSet - the features already specified in the server configuration
     * @param classFiles - a set of class files for the generator to handle. Should be a subset of allClassesDirectories
     * @param allClassesDirectories - the directories containing all the class files of the application
     * @param deployedAppFilePath - the absolute path to the xml config of the loose application
     * @param logLocation - directory name relative to project or absolute path passed to feature generator
     * @param targetJavaEE - generate features valid for the indicated version of EE
     * @param targetMicroProfile - generate features valid for the indicated version of MicroProfile
     * @param optimize - true value means to scan all the classes in allClassesDirectories rather than just the
     *                   classes in the classFiles parameter. currentFeatureSet is still used as the basis of
     *                   the feature set.
     * @return - a set of features that will allow the application to run in a Liberty server
     * @throws PluginExecutionException - any exception that prevents the generator from running
     * @throws NoRecommendationException - indicates a problem and there are no recommended features
     * @throws RecommendationSetException - indicates a problem but the generator was able to generate a set of
     *                                      features that should work to run the application
     * @throws FeatureModifiedException - indicates a problem but the generator was able to generate a set of features 
     *                                      that should work if certain features are modified
     * @throws FeatureUnavailableException - indicates a problem between required features and required MP/EE levels but
     *                                      the generator was able to generate a set of features that should be removed
     * @throws IllegalTargetException - indicates one or both of the MP or EE versions is not supported by the feature generator
     * @throws IllegalTargetComboException - indicates the MP or EE version parameters are not supported by the feature
     *                                       generator when used in combination with each other. E.g. EE 7 and MP 2.1
     */
    public Set<String> runFeatureGenerator(Set<String> currentFeatureSet, List<String> classFiles, String[] deployedAppFilePaths,
            String logLocation, String targetJavaEE, String targetMicroProfile, Map featureListFileMap, boolean optimize)
            throws PluginExecutionException, NoRecommendationException, RecommendationSetException, FeatureModifiedException,
            FeatureUnavailableException, IllegalTargetException, IllegalTargetComboException, VersionlessFeatureDetectedException,
            IOErrorReadingXMLException {
        Set<String> generatedFeatureList = null;
        if (featureGenJar != null && featureGenJar.exists()) {
            // if we are already generating features for all class files (optimize=true) and
            // we are not passing any user specified features (currentFeatureSet is empty)
            // we do not need to rerun the feature generator if it fails
            boolean reRunIfFailed = !currentFeatureSet.isEmpty() || !optimize;
            try {
                Method generateFeatureSetMethod = getGeneratorMethod();
                Set<String> binaryInputs = getBinaryInputs(classFiles, deployedAppFilePaths, optimize);
                if (binaryInputs.isEmpty()) {
                    warn("There are no valid input files for Liberty feature generation.");
                    return generatedFeatureList;
                }

                String logLevel;
                if (isDebugEnabled()) {
                    logLevel = "*=FINE"; // generate messages for debugging by support team
                } else {
                    logLevel = "*=OFF"; // regular messages are turned off by default
                }
                debug("Calling " + featureGenJar.getName() + " with the following inputs...\n" +
                        "  binaryInputs: " + binaryInputs + "\n" +
                        "  targetJavaEE: " + targetJavaEE + "\n" +
                        "  targetMicroP: " + targetMicroProfile + "\n" +
                        "  currentFeatures: " + currentFeatureSet + "\n" +
                        "  featureListFileMap: " + featureListFileMap + "\n" +
                        "  logLocation: " + logLocation + "\n" +
                        "  logLevel: " + logLevel + "\n" +
                        "  locale: " + java.util.Locale.getDefault());
                // argument names: binaryInputs, targetJavaEE, targetMicroProfile, currentFeatures, featureListFileMap??, logLocation, logLevel, locale
                generatedFeatureList = (Set<String>) generateFeatureSetMethod.invoke(null, binaryInputs, targetJavaEE, targetMicroProfile,
                        currentFeatureSet, featureListFileMap, logLocation, logLevel, java.util.Locale.getDefault());
                for (String s : generatedFeatureList) {debug(s);};
            } catch (InvocationTargetException ite) {
                // This is the exception from the JVM that indicates there was an exception in the method we
                // called through reflection. We must extract the actual exception from the 'cause' field.
                // 1. ProvidedFeatureConflictException means the currentFeatureSet contains conflicts.
                // 2. FeatureConflictException means the binary files scanned conflict with each other or with
                // the currentFeatureSet parameter.
                // 3. RequiredFeatureModifiedException means the generator can make a working list of features but
                // only if certain inputs are changed.
                // 4. FeatureNotAvailableAtRequestedLevelException means the features passed or binary files
                // scanned require features that do not exist at the requested EE or MP levels.
                // 5. IllegalTargetException means that the Java or Jakarta EE version or the MicroProfile version
                // we read from the build file is out of range for the feature generator. For EE we only use the first
                // digit: ee6 to ee9. For MP we use the first two digits mp1.2 to mp5.0.
                // 6. IllegalTargetCombinationException means that the EE level and the MP level are not compatible.
                Throwable generatorException = ite.getCause();
                if (generatorException.getClass().getName().equals(PROVIDED_FEATURE_EXCEPTION)) {
                    // The list of features from the app is passed in but it contains conflicts
                    Set<String> conflicts = getFeatures(generatorException);
                    // always rerun feature generator in this scenario, this exception only occurs if a current feature list is passed to feature generator
                    Set<String> sampleFeatureList = reRunFeatureGenerator(deployedAppFilePaths, logLocation, targetJavaEE, targetMicroProfile, featureListFileMap);
                    if (sampleFeatureList == null) {
                        throw new NoRecommendationException(conflicts);
                    } else {
                        throw new RecommendationSetException(true, conflicts, sampleFeatureList);
                    }
                } else if (generatorException.getClass().getName().equals(FEATURE_CONFLICT_EXCEPTION)) {
                    // The scanned files conflict with each other or with current features
                    Set<String> conflicts = getFeatures(generatorException);
                    //  rerun feature generator with all class files and without the current feature set to get feature recommendations
                    Set<String> sampleFeatureList = reRunIfFailed ? reRunFeatureGenerator(deployedAppFilePaths, logLocation, targetJavaEE, targetMicroProfile, featureListFileMap): null;
                    if (sampleFeatureList == null) {
                        throw new NoRecommendationException(conflicts);
                    } else {
                        throw new RecommendationSetException(false, conflicts, sampleFeatureList);
                    }
                } else if (generatorException.getClass().getName().equals(FEATURE_MODIFIED_EXCEPTION)) {
                    // The scanned files conflict and the generator suggests modifying some features
                    Set<String> modifications = getFeatures(generatorException);
                    //  rerun feature generator with all class files and without the current feature set
                    Set<String> sampleFeatureList = reRunIfFailed ? reRunFeatureGenerator(deployedAppFilePaths, logLocation, targetJavaEE, targetMicroProfile, featureListFileMap) : null;
                    throw new FeatureModifiedException(modifications, 
                            (sampleFeatureList == null) ? getNoSampleFeatureList() : sampleFeatureList, generatorException.getLocalizedMessage());
                } else if (generatorException.getClass().getName().equals(FEATURE_NOT_AVAILABLE_EXCEPTION)) {
                    // The list of features required by app or passed to feature generator do not exist
                    // at the required EE or MP level
                    Set<String> conflicts = getFeatures(generatorException);
                    Set<String> unavailableFeatures = getUnavailableEEFeatures(generatorException);
                    unavailableFeatures.addAll(getUnavailableMPFeatures(generatorException));
                    throw new FeatureUnavailableException(conflicts, unavailableFeatures, targetMicroProfile,
                            targetJavaEE);
                } else if (generatorException.getClass().getName().equals(ILLEGAL_TARGET_EXCEPTION)) {
                    // The EE and/or the MP version number is out of range
                    throw new IllegalTargetException(getInvalidEETarget(generatorException), getInvalidMPTarget(generatorException));
                } else if (generatorException.getClass().getName().equals(ILLEGAL_TARGET_COMBINATION_EXCEPTION)) {
                    // The EE and MP version numbers are in range but they are not compatible with each other based on the standards.
                    throw new IllegalTargetComboException(getInvalidEETarget(generatorException), getInvalidMPTarget(generatorException));
                } else if (generatorException.getClass().getName().equals(VERSIONLESS_FEATURE_EXCEPTION)) {
                    // One of the existing features has no version specified and the feature generator does not support this.
                    throw new VersionlessFeatureDetectedException();
                } else if (generatorException.getClass().getName().contains("java.lang.IllegalArgumentException")) {
                    // Used by feature generator 22.0.0.3, remove after 22.0.0.4 is in sonatype
                    // TODO: Affected by issue #1558
                    String msg = generatorException.getMessage();
                    if (msg.contains("CWMIG12056E")) {
                        if (msg.contains("targetJavaEE")) {
                            throw new PluginExecutionException(FEATURE_GEN_INVALID_EE_MESSAGE);
                        } else if (msg.contains("targetMicroProfile")) {
                            throw new PluginExecutionException(FEATURE_GEN_INVALID_MP_MESSAGE);
                        }
                    }
                    // otherwise exit this if statement and execute default behaviour.
                }
                debug("Exception from feature generator.", generatorException);
                throw new PluginExecutionException("Error scanning the application for Liberty features: " + generatorException.toString());
            } catch (MalformedURLException|ClassNotFoundException|NoSuchMethodException|IllegalAccessException loadingException){
                Object o = loadingException.getCause();
                if (o != null) {
                    debug("Caused by exception:"+loadingException.getCause().getClass().getName());
                    debug("Caused by exception message:"+loadingException.getCause().getMessage());
                }
                throw new PluginExecutionException("An error occurred when trying to call the feature generator jar: " + loadingException.toString());
            }
        } else {
            if (featureGenJar == null) {
                throw new PluginExecutionException("The feature generator jar location is not defined.");
            } else {
                throw new PluginExecutionException("Could not find the feature generator jar at " + featureGenJar.getAbsolutePath());
            }
        }
        return generatedFeatureList;
    }

    /**
     * The method is intended to call the feature generator to generate a list of the optimal features for an
     * application. This optimal list can be reported to the user as a suggested list of features.
     * 
     * In order to generate the optimal list we must scan all classes in the application and we do not consider
     * the features already specified in the server configuration (server.xml).
     * 
     * @param deployedAppFilePath - the generator will find all the class files in this file
     * @param logLocation - directory name relative to project or absolute path passed to feature generator
     * @param targetJavaEE - generate features valid for the indicated version of EE
     * @param targetMicroProfile - generate features valid for the indicated version of MicroProfile
     * @return - a set of features that will allow the application to run in a Liberty server
     * @throws PluginExecutionException - any exception that prevents the generator from running
     */
    public Set<String> reRunFeatureGenerator(String[] deployedAppFilePaths, String logLocation, String targetJavaEE, String targetMicroProfile,
            Map featureListFileMap) throws PluginExecutionException, IOErrorReadingXMLException {
        Set<String> generatedFeatureList = null;
        try {
            Method generateFeatureSetMethod = getGeneratorMethod();
            Set<String> binaryInputs = getBinaryInputs(null, deployedAppFilePaths, true);
            Set<String> currentFeaturesSet = new HashSet<String>(); // when re-running always pass in no features
            String logLevel;
            if (isDebugEnabled()) {
                logLevel = "*=FINE";  // generate messages for debugging by support team
            } else {
                logLevel = "*=OFF"; // regular messages are turned off by default
            }
            debug("Recalling feature generator with the following inputs...\n" +
                  "  binaryInputs: " + binaryInputs + "\n" +
                  "  targetJavaEE: " + targetJavaEE + "\n" +
                  "  targetMicroP: " + targetMicroProfile + "\n" +
                  "  currentFeatures: " + currentFeaturesSet + "\n" +
                  "  logLocation: " + logLocation + "\n" +
                  "  logLevel: " + logLevel + "\n" +
                  "  locale: " + java.util.Locale.getDefault());
            generatedFeatureList = (Set<String>) generateFeatureSetMethod.invoke(null, binaryInputs, targetJavaEE, targetMicroProfile,
                    currentFeaturesSet, featureListFileMap, logLocation, logLevel, java.util.Locale.getDefault());
            for (String s : generatedFeatureList) {debug(s);};
        } catch (InvocationTargetException ite) {
            Throwable generatorException = ite.getCause();
            if (generatorException.getClass().getName().equals(PROVIDED_FEATURE_EXCEPTION)) {
                // this happens when the list of features passed in contains conflicts so now no recommendation possible
                debug("RuntimeException from re-run of feature generator", generatorException); // shouldn't happen
                generatedFeatureList = null;
            } else if (generatorException.getClass().getName().equals(FEATURE_CONFLICT_EXCEPTION)) {
                // The features in the scanned files conflict with each other, no recommendation possible
                generatedFeatureList = getNoSampleFeatureList();
            } else if (generatorException.getClass().getName().equals(FEATURE_MODIFIED_EXCEPTION)) {
                // The features in the scanned files conflict with each other, no recommendation possible
                generatedFeatureList = getNoSampleFeatureList();
            } else {
                debug("Exception from rerunning feature generator.", generatorException);
                throw new PluginExecutionException("Error scanning the application for Liberty feature recommendations: " + generatorException.toString());
            }
        } catch (MalformedURLException|ClassNotFoundException|NoSuchMethodException|IllegalAccessException loadingException){
            Object o = loadingException.getCause();
            if (o != null) {
                debug("Caused by exception2:"+loadingException.getCause().getClass().getName());
                debug("Caused by exception message2:"+loadingException.getCause().getMessage());
            }
            throw new PluginExecutionException("An error occurred when trying to call the feature generator jar for Liberty feature recommendations: " + loadingException.toString());
        }
        return generatedFeatureList;
    }

    private Set<String> getNoSampleFeatureList() {
        Set<String> sampleFeatureList;
        sampleFeatureList = new HashSet<String>();
        sampleFeatureList.add(FEATURE_GEN_CONFLICT_MESSAGE4);
        return sampleFeatureList;
    }

    private ClassLoader getGeneratorClassLoader() throws MalformedURLException {
        if (featureGenClassLoader == null) {
            ClassLoader cl = this.getClass().getClassLoader();
            featureGenClassLoader = new URLClassLoader(new URL[] { featureGenJar.toURI().toURL() }, cl);
        }
        return featureGenClassLoader;
    }

    private Class getGeneratorClass() throws MalformedURLException, ClassNotFoundException {
        if (featureGenClass == null) {
            ClassLoader cl = getGeneratorClassLoader();
            featureGenClass = cl.loadClass("com.ibm.websphere.binary.cmdline.BinaryScanner");
        }
        return featureGenClass;
    }

    private Method getGeneratorMethod() throws MalformedURLException, ClassNotFoundException, NoSuchMethodException, PluginExecutionException, SecurityException {
        if (featureGenMethod == null) {
            Class driveScan = getGeneratorClass();
            // Method name and return type: Set<String> generateFeatureList()
            // arg types: Set<String>, String, String, Set<String>, Map, String, String, Locale
            // arg names: binaryInputs, targetJavaEE, targetMicroProfile, currentFeatures, featureListFileMap, logLocation, logLevel, locale

            featureGenMethod = driveScan.getMethod("generateFeatureList", Set.class, String.class, String.class,
                    Set.class, Map.class, String.class, String.class, java.util.Locale.class);
            if (featureGenMethod == null) {
                throw new PluginExecutionException("Error finding feature generator method using reflection");
            }
        }
        return featureGenMethod;
    }

    // Required is either some type of app file or some class files. This is checked by the caller to runFeatureGenerator()
    private Set<String> getBinaryInputs(List<String> classFiles, String[] deployedAppFilePaths, boolean optimize) throws IOErrorReadingXMLException {
        Set<String> resultSet = new HashSet<String>();
        if (optimize) {
            if (deployedAppFilePaths != null) {
                // Use either the loose app config or a regular application deployment binary file (ear/war/jar)
                for (String deployedAppFilePath : deployedAppFilePaths) {
                    resultSet.addAll(handleDeployedAppFilePath(deployedAppFilePath));
                }
            }
        } else {
            // incremental generate features passes only individual class files to the scanner
            if (classFiles != null && !classFiles.isEmpty()) {
                resultSet.addAll(classFiles);
            }
        }
        return resultSet;
    }

    // if the app is a loose app then add all its directories to the result set otherwise add the archive to the result set
    // Note the applicationPath could also be a classes directory for certain project types.
    private Set<String> handleDeployedAppFilePath(String applicationPath) throws IOErrorReadingXMLException {
        Set<String> resultSet = new HashSet<>();
        if (applicationPath.endsWith(".xml")) {
            try {
                // extract the file names from the xml file
                File looseAppFile = new File(applicationPath);
                if (looseAppFile.exists()) {
                    Set<String> diskPaths = ServerConfigDocument.getSourceOnDiskPaths(looseAppFile);
                    if (diskPaths.isEmpty()) {
                        error("This file cannot be analyzed for Liberty features because it is a loose application archive that does not specify any application directories: " + applicationPath);
                    } else {
                        resultSet.addAll(diskPaths);
                    }
                } else {
                    debug("Error, specified application file does not exist:" + applicationPath);
                }
            } catch (IOException e) {
                throw new IOErrorReadingXMLException();
            }
        } else {
            resultSet.add(applicationPath);
        }
        return resultSet;
    }

    // validate the path string of the application against the list of supported file extensions
    public static boolean validateLibertyApp(String applicationPath) {
        if (applicationPath == null) {
            return false;
        }
        for (String appType : FEATURE_GEN_APP_TYPES) {
            if (applicationPath.endsWith(appType)) {
                return true;
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private Set<String> getFeatures(Throwable generatorResponse) {
        return (Set<String>) getMethodResult(generatorResponse, "getFeatures");
    }

    @SuppressWarnings("unchecked")
    private Set<String> getUnavailableMPFeatures(Throwable generatorResponse) {
        return (Set<String>) getMethodResult(generatorResponse, "getUnavailableMPFeatures");
    }
    @SuppressWarnings("unchecked")
    private Set<String> getUnavailableEEFeatures(Throwable generatorResponse) {
        return (Set<String>) getMethodResult(generatorResponse, "getUnavailableEEFeatures");
    }

    @SuppressWarnings("unchecked")
    private String getInvalidMPTarget(Throwable generatorResponse) {
        return (String) getMethodResult(generatorResponse, "getIllegalMPTarget");
    }
    @SuppressWarnings("unchecked")
    private String getInvalidEETarget(Throwable generatorResponse) {
        return (String) getMethodResult(generatorResponse, "getIllegalEETarget");
    }

    @SuppressWarnings("unchecked")
    private Object getMethodResult(Throwable generatorResponse, String method) {
        try {
            ClassLoader cl = getGeneratorClassLoader();
            @SuppressWarnings("rawtypes")
            Class featureConflictException = cl.loadClass(generatorResponse.getClass().getName());
            Method featureMethod = featureConflictException.getMethod(method);
            if (featureMethod == null) {
                debug("Error finding " + generatorResponse.getClass().getName() + " method " + method + " using reflection");
                return null;
            }
            return featureMethod.invoke(generatorResponse);
        } catch (ClassNotFoundException | MalformedURLException | NoSuchMethodException | SecurityException | IllegalAccessException | IllegalArgumentException | InvocationTargetException x) {
            debug("An error occurred when trying to call the feature generator jar " + method + ":"+x.getClass().getName(), x);
            Throwable cause = x.getCause();
            if (cause != null) {
                debug("Caused by exception:"+cause.getClass().getName());
                debug("Caused by exception message:" + cause.getMessage());
            }
        }
        return null;
    }

    /**
     * Create the string required by the feature generator parameter targetJavaEE
     * E.g. ee7, ee8 etc
     * @param ver the String value version number read from the build file (pom.xml, build.gradle)
     *           E.g. 8, 8.0, 8.0.0 etc. This is verified by the parser and cannot be blank.
     * @return String parameter passed to feature generator
     */
    public static String composeEEVersion(String ver) {
        if (ver == null) {
            return null;
        }
        String majorVersion;
        int offset = ver.indexOf(".");
        majorVersion = (offset == -1) ? ver : ver.substring(0, offset);
        return FEATURE_GEN_EE_PREFIX + majorVersion;
    }

    /**
     * Create the string required by the feature generator parameter targetMicroProfile
     * E.g. mp1.3, mp4.1 etc
     * @param ver the String value version number read from the build file (pom.xml, build.gradle)
     *           E.g. 1, 2.1 etc. This is verified by the parser and cannot be blank.
     * @return String parameter passed to feature generator or null in case of error
     */
    public static String composeMPVersion(String ver) {
        if (ver == null) {
            return null;
        }
        int offset = ver.indexOf("-RC"); // clean up 4.1-RC to 4.1
        if (offset > 0) {
            ver = ver.substring(0, offset);
        }
        String[] parts = ver.split("\\.", 3); // feature generator only recognises the first two values. Regex for "." char
        if (parts.length > 1 &&
                parts[0] != null && !parts[0].isEmpty() && parts[1] != null && !parts[1].isEmpty()) {
            return FEATURE_GEN_MP_PREFIX + parts[0] + "." + parts[1];
        }
        return null;
    }

    /**
     * Convenience method to build the string reported to the user when the exception is detected.
     * 
     * This is used after the caller has analyzed the Java or Jakarta EE version number and the MicroProfile
     * version number and generated argument values to pass to the feature generator. If the feature generator
     * detects a problem and throws an exception it reports the invalid arguments. We must map the invalid
     * arguments back to the user specified version number in order to fix the problem.
     * 
     * @param invalidEEArg - the argument passed to the feature generator which may be returned as invalid.
     * @param invalidMPArg - the argument passed to the feature generator which may be returned as invalid.
     * @param eeVersion - the user specified version string from the build file used to generate the arg.
     * @param mpVersion - the user specified version string from the build file used to generate the arg.
     * @return a string we can report to the user to report an error or errors and guide the effort to fix it.
     */
    public static String buildInvalidArgExceptionMessage(String invalidEEArg, String invalidMPArg, String eeVersion, String mpVersion) {
        String messages = null;
        if (invalidEEArg != null) {
            messages = String.format(FEATURE_GEN_INVALID_EE_MESSAGE, eeVersion);
        }
        if (invalidMPArg != null) {
            if (messages != null) {
                messages += "\n" ;
                messages += String.format(FEATURE_GEN_INVALID_MP_MESSAGE, mpVersion);
            } else {
                messages = String.format(FEATURE_GEN_INVALID_MP_MESSAGE, mpVersion);
            }
        }
        if (messages == null) { // We need to be prepared for this situation from the feature generator.
            messages = FEATURE_GEN_INVALID_EEMPARG_MESSAGE;
        }
        return messages;
    }

    // A class to pass the list of conflicts back to the caller.
    public class NoRecommendationException extends Exception {
        private static final long serialVersionUID = 1L;
        Set<String> conflicts;
        NoRecommendationException(Set<String> conflictSet) {
            conflicts = conflictSet;
        }
        public Set<String> getConflicts() {
            return conflicts;
        }
    }

    // A class that encapsulates a list of conflicting features, a suggested list of replacements
    // and a flag that indicates whether the conflicts were found in the features existing in the
    // app's server config or if the conflicts exist in the binary files we examined.
    public class RecommendationSetException extends Exception {
        private static final long serialVersionUID = 1L;
        boolean existingFeaturesConflict;
        Set<String> conflicts;
        Set<String> suggestions;
        RecommendationSetException(boolean existing, Set<String> conflictSet, Set<String> suggestionSet) {
            existingFeaturesConflict = existing;
            conflicts = conflictSet;
            suggestions = suggestionSet;
        }
        public boolean isExistingFeaturesConflict() {
            return existingFeaturesConflict;
        }
        public Set<String> getConflicts() {
            return conflicts;
        }
        public Set<String> getSuggestions() {
            return suggestions;
        }
    }

    // A class to pass the list of modified features back to the caller.
    public class FeatureModifiedException extends Exception {
        private static final long serialVersionUID = 1L;
        Set<String> features;
        Set<String> suggestions;
        String message;
        FeatureModifiedException(Set<String> featureSet, Set<String> suggestionSet, String message) {
            features = featureSet;
            suggestions = suggestionSet;
            this.message = message;
        }
        public Set<String> getFeatures() {
            return features;
        }
        public Set<String> getSuggestions() {
            return suggestions;
        }
        public String getMessage() {
            return message;
        }
    }

    // A class to pass the list of unavailable features back to the caller.
    public class FeatureUnavailableException extends Exception {
        private static final long serialVersionUID = 1L;
        Set<String> conflicts;
        Set<String> unavailableFeatures;
        String mpLevel;
        String eeLevel;
        FeatureUnavailableException(Set<String> conflictsSet, Set<String> unavailableFeaturesSet, String mpLevel, String eeLevel) {
            conflicts = conflictsSet;
            unavailableFeatures = unavailableFeaturesSet;
            this.mpLevel = mpLevel;
            this.eeLevel = eeLevel;
        }
        public Set<String> getConflicts() {
            return conflicts;
        }
        public Set<String> getUnavailableFeatures() {
            return unavailableFeatures;
        }
        public String getEELevel() {
            return eeLevel;
        }
        public String getMPLevel() {
            return mpLevel;
        }
    }

    public abstract class AbstractIllegalTargetException extends Exception {
        private static final long serialVersionUID = 1L;
        String eeLevel;
        String mpLevel;
        AbstractIllegalTargetException(String eeLevel, String mpLevel) {
            this.eeLevel = eeLevel;
            this.mpLevel = mpLevel;
        }
        public String getEELevel() {
            return eeLevel;
        }
        public String getMPLevel() {
            return mpLevel;
        }
    }

    // A class to pass the invalid EE and MP parameters back to the caller.
    public class IllegalTargetException extends AbstractIllegalTargetException {
        private static final long serialVersionUID = 1L;
        IllegalTargetException(String eeLevel, String mpLevel) {
            super(eeLevel, mpLevel);
        }
    }

    // A class to pass the EE and MP parameters which do not work together back to the caller.
    public class IllegalTargetComboException extends AbstractIllegalTargetException {
        private static final long serialVersionUID = 1L;
        IllegalTargetComboException(String eeLevel, String mpLevel) {
            super(eeLevel, mpLevel);
        }
    }

    public class VersionlessFeatureDetectedException extends Exception {
        private static final long serialVersionUID = 1L;
    }

    public class IOErrorReadingXMLException extends Exception {
        private static final long serialVersionUID = 1L;
    }
}
