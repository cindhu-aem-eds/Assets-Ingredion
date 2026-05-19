package com.ingredion.core.schedulers;

import com.ingredion.core.services.executor.ImporterExecutorService;
import com.ingredion.core.services.options.ImporterOptions;

import org.apache.sling.event.jobs.Job;
import org.apache.sling.event.jobs.JobManager;
import org.apache.sling.event.jobs.consumer.JobConsumer;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


@Component(
        service = JobConsumer.class,
        immediate = true,
        property = {
                JobConsumer.PROPERTY_TOPICS + "=" + ImporterJobScheduler.IMPORTER_JOB_TOPIC
        }
)
public class ImporterJobConsumer implements JobConsumer {

@Reference
    ImporterExecutorService importerExecutorService;

    @Reference
    private JobManager jobManager;
    private static final Logger LOG = LoggerFactory.getLogger(ImporterJobConsumer.class);
    // Job enabled/disabled flag
    private  boolean enabled = false;

    @Override
    public JobResult process(Job job) {
        try {
            LOG.info("ImporterJobConsumer process started ");
            ImporterOptions options = new ImporterOptions();
            options.setTechnicalDocuments((Boolean) Boolean.parseBoolean(job.getProperty("import_technical_documents").toString()));
            options.setSds((Boolean) Boolean.parseBoolean(job.getProperty("import_sds").toString()));
            options.setForce((Boolean) Boolean.parseBoolean(job.getProperty("import_force").toString()));
            options.setReplicate((Boolean) Boolean.parseBoolean(job.getProperty("import_replicate").toString()));
            options.setProducts((Boolean) Boolean.parseBoolean(job.getProperty("import_products").toString()));
            LOG.info("Import options - tech doc {} sds {} force {} replicate {} products {}", Boolean.parseBoolean(job.getProperty("import_technical_documents").toString()),Boolean.parseBoolean(job.getProperty("import_sds").toString()),Boolean.parseBoolean(job.getProperty("import_force").toString()),Boolean.parseBoolean(job.getProperty("import_replicate").toString()),Boolean.parseBoolean(job.getProperty("import_products").toString()));
            LOG.info("Import options - technical doc {} sds {} force {} replicate {} products {}",options.isTechnicalDocuments(), options.isSds(), options.isForce(), options.isReplicate(), options.isProducts());
            enabled = Boolean.parseBoolean(job.getProperty("import_enabled").toString());
            if (enabled) {
                LOG.info("Running Importer job with options: {} ", options);
                importerExecutorService.runImport(options);
            }
            else{
                LOG.info("Importer job is disabled.");
            }
            return JobResult.OK;
        } catch (RuntimeException e) {
            LOG.error("Runtime error running Importer job", e);
            return JobResult.FAILED;
        } catch (Exception e) {
            // Fallback for any other exceptions
            LOG.error("Error running Importer job", e);
            return JobResult.FAILED;
        }
    }
}
