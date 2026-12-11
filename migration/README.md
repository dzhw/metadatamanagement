# Database migrations

This directory contains one-off MongoDB migration scripts:

| Directory | Purpose |
|---|---|
| `instruments-attachments-default-descriptions` | fills the default "description" of instrument attachments (see below) |
| `subdataset-default-descriptions` | fills the default "description" of sub data sets (see below) |
| `insert-default-approvedusages` | sets `approvedUsageList` to `["SCIENTIFIC_USE"]` on all data packages without this field |
| `add-institutions-to-persons` | copies the institutions of a data/analysis package to its persons that have no institutions yet (needed for the DataCite affiliations incl. ROR IDs) |

The scripts in `insert-default-approvedusages` and `add-institutions-to-persons` select the database themselves (`use('metadatamanagement')`), so they can be run directly in the MongoDB shell or the MongoDB extension for VS Code.

## Migration of default strings

The following process has to be executed only once. The two folders `instruments-attachments-default-descriptions` and `subdataset-default-descriptions` contain javascript files which are used to correct some fields in MongoDB. In particular, this concerns the "description" field in the subdatasets. This should be filled with a default value depending on the selected accessway (download-cuf, onsite-suf,...). Similarly, the "description" field in the instrument attachments is filled with a default value depending on the selected type (questionnaire, question flow,...).
To execute these scripts, the MongoDB client (MongoDB Compass) must be used. Once you have connected to the "metadatamanagement" database, you can open the MongoDB shell (see screenshot below). Here you must first select the correct DB:

```
use metadatamanagement
```

Then the content of the javascript files can be copied, pasted into the MongoDB shell and executed.


![mongodb-shell](https://github.com/dzhw/metadatamanagement/assets/118182853/3fbecc9e-8e40-40d9-90c3-25b84e3c2d50)
