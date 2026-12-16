/*
 * Copyright (c) 2016, FPS BOSA DG DT
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * * Redistributions of source code must retain the above copyright notice, this
 *   list of conditions and the following disclaimer.
 * * Redistributions in binary form must reproduce the above copyright notice,
 *   this list of conditions and the following disclaimer in the documentation
 *   and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 */
package be.gov.data.tools;


import be.gov.data.dcat.vocab.CONTENT;
import be.gov.data.dcat.vocab.DCATAP;
import be.gov.data.dcat.vocab.SDMX;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Optional;

import java.util.Set;
import java.util.stream.Collectors;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;

import net.sf.saxon.Configuration;
import net.sf.saxon.s9api.Processor;
import net.sf.saxon.s9api.SaxonApiException;
import net.sf.saxon.s9api.Serializer;
import net.sf.saxon.s9api.Serializer.Property;

import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.Literal;
import org.eclipse.rdf4j.model.Resource;
import org.eclipse.rdf4j.model.Statement;
import org.eclipse.rdf4j.model.Value;
import org.eclipse.rdf4j.model.impl.ValidatingValueFactory;

import org.eclipse.rdf4j.model.vocabulary.DCAT;
import org.eclipse.rdf4j.model.vocabulary.DCTERMS;
import org.eclipse.rdf4j.model.vocabulary.FOAF;
import org.eclipse.rdf4j.model.vocabulary.GEO;
import org.eclipse.rdf4j.model.vocabulary.ORG;
import org.eclipse.rdf4j.model.vocabulary.OWL;
import org.eclipse.rdf4j.model.vocabulary.PROV;
import org.eclipse.rdf4j.model.vocabulary.RDF;
import org.eclipse.rdf4j.model.vocabulary.RDFS;
import org.eclipse.rdf4j.model.vocabulary.SKOS;
import org.eclipse.rdf4j.model.vocabulary.VCARD4;
import org.eclipse.rdf4j.model.vocabulary.XSD;
import org.eclipse.rdf4j.model.vocabulary.annotation.DQV;
import org.eclipse.rdf4j.model.vocabulary.annotation.OA;
import org.eclipse.rdf4j.model.vocabulary.biblio.BIBO;
import org.eclipse.rdf4j.model.vocabulary.eu.ADMS;
import org.eclipse.rdf4j.model.vocabulary.eu.CiteDCATAP;
import org.eclipse.rdf4j.model.vocabulary.eu.DCATAPHVD;
import org.eclipse.rdf4j.model.vocabulary.eu.ELI;
import org.eclipse.rdf4j.model.vocabulary.eu.GeoDCATAP;
import org.eclipse.rdf4j.model.vocabulary.eu.MobilityDCATAP;

import org.eclipse.rdf4j.repository.Repository;
import org.eclipse.rdf4j.repository.RepositoryConnection;
import org.eclipse.rdf4j.repository.RepositoryResult;
import org.eclipse.rdf4j.repository.sail.SailRepository;
import org.eclipse.rdf4j.rio.ParserConfig;
import org.eclipse.rdf4j.rio.RDFFormat;
import org.eclipse.rdf4j.rio.RDFParser;
import org.eclipse.rdf4j.rio.Rio;
import org.eclipse.rdf4j.rio.helpers.BasicParserSettings;
import org.eclipse.rdf4j.rio.helpers.XMLParserSettings;
import org.eclipse.rdf4j.rio.ntriples.NTriplesParserSettings;
import org.eclipse.rdf4j.sail.memory.MemoryStore;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Converts to a "nice" XML serialization, for the European Data Portal and other users.
 *
 * @author Bart Hanssens
 */
public class EDP {

	private final static Logger LOG = LoggerFactory.getLogger(EDP.class);

	private final static String WELL_KNOWN = "/.well-known/genid";
	//private final static String ANYURI = "http://www.w3.org/2001/XMLSchema#anyURI";

	private final static String BASE_URI = "http://base.data.gov.be";

	private final static Set<IRI> CONCEPTS = new HashSet<>(250);

	private final static Set<String> IDENTIFIERS = new HashSet<>(25000);

	/**
	 * Write XML namespace prefixes
	 *
	 * @param w writer
	 * @throws XMLStreamException
	 */
	private static void writePrefixes(XMLStreamWriter w) throws XMLStreamException {
		w.writeNamespace(ADMS.PREFIX, ADMS.NAMESPACE);
		w.writeNamespace(BIBO.PREFIX, BIBO.NAMESPACE);
		w.writeNamespace(CiteDCATAP.PREFIX, CiteDCATAP.NAMESPACE);
		w.writeNamespace("cnt", "http://www.w3.org/2011/content#");
		w.writeNamespace(DCAT.PREFIX, DCAT.NAMESPACE);
		w.writeNamespace(DCATAPHVD.PREFIX, DCATAPHVD.NAMESPACE);
		w.writeNamespace("dct", DCTERMS.NAMESPACE);
		w.writeNamespace(DQV.PREFIX, DQV.NAMESPACE);
		w.writeNamespace(ELI.PREFIX, ELI.NAMESPACE);
		w.writeNamespace(FOAF.PREFIX, FOAF.NAMESPACE);
		w.writeNamespace(GEO.PREFIX, GEO.NAMESPACE);
		w.writeNamespace(GeoDCATAP.PREFIX, GeoDCATAP.NAMESPACE);
		w.writeNamespace(MobilityDCATAP.PREFIX, MobilityDCATAP.NAMESPACE);
		w.writeNamespace(OA.PREFIX, OA.NAMESPACE);
		w.writeNamespace(ORG.PREFIX, ORG.NAMESPACE);
		w.writeNamespace(OWL.PREFIX, OWL.NAMESPACE);
		w.writeNamespace(PROV.PREFIX, PROV.NAMESPACE);
		w.writeNamespace(RDF.PREFIX, RDF.NAMESPACE);
		w.writeNamespace(RDFS.PREFIX, RDFS.NAMESPACE);
		w.writeNamespace("sdmx", "http://purl.org/linked-data/sdmx/2009/attribute#");
		w.writeNamespace(SKOS.PREFIX, SKOS.NAMESPACE);
		w.writeNamespace(VCARD4.PREFIX, VCARD4.NAMESPACE);
		w.writeNamespace(XSD.PREFIX, XSD.NAMESPACE);
	}

	/**
	 * Add to the list of SKOS concepts
	 * 
	 * @param iri 
	 */
	private static void addSkosConcept(IRI iri) {
		if (iri != null && !iri.stringValue().contains(WELL_KNOWN)) {
			CONCEPTS.add(iri);
		}
	}

	/**
	 * Write literal (date, anyURI, string...) to XML file
	 *
	 * @param w XML writer
	 * @param el element name
	 * @param val value
	 * @throws XMLStreamException
	 */
	private static void writeLiteralOrReference(XMLStreamWriter w, String el, Value val)
		throws XMLStreamException {
		if (val instanceof Literal literal) {
			w.writeStartElement(el);
			// write language or datatype
			String lang = literal.getLanguage().orElse("");
			if (!lang.isEmpty()) {
				w.writeAttribute("xml:lang", lang);
			} else {
				IRI dtype = literal.getDatatype();
				if ((dtype != null) && !dtype.equals(XSD.STRING)) {
					w.writeAttribute("rdf:datatype", dtype.toString());
				}
			}
			String str = val.stringValue();
			if (str.contains("<")) {
				w.writeCData(str);
			} else {
				w.writeCharacters(str);
			}
			w.writeEndElement();
		} else if (val instanceof IRI iri) {
			w.writeEmptyElement(el);
			w.writeAttribute("rdf:resource", iri.stringValue());
			//w.writeCharacters(val.stringValue());
			//w.writeEndElement();
		}
	}

	/**
	 * Write generic info on (nested) elements
	 * 
	 * @param w
	 * @param con
	 * @param iri 
	 */
	private static void writeGenericInfo(XMLStreamWriter w, RepositoryConnection con, IRI iri) throws XMLStreamException {
		writeReferences(w, con, iri, DCTERMS.TYPE, "dct:type");
		writeLiterals(w, con, iri, DCTERMS.TITLE, "dct:title");
		writeLiterals(w, con, iri, DCTERMS.DESCRIPTION, "dct:description");
		writeLiterals(w, con, iri, SKOS.PREF_LABEL, "skos:prefLabel");
		writeLiterals(w, con, iri, SKOS.NOTATION, "skos:notation");
		writeReferences(w, con, iri, SKOS.EXACT_MATCH, "skos:exactMatch");
		writeLiterals(w, con, iri, ADMS.schemaAgency, "adms:schemaAgency");
	}
	
	/**
	 * Write multiple literals
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param uri URI of the dataset
	 * @param pred RDF predicate
	 * @param el element name
	 * @throws XMLStreamException
	 */
	private static void writeLiterals(XMLStreamWriter w, RepositoryConnection con,
		Resource uri, IRI pred, String el) throws XMLStreamException {
		try (RepositoryResult<Statement> res = con.getStatements(uri, pred, null)) {
			while (res.hasNext()) {
				writeLiteralOrReference(w, el, res.next().getObject());
			}
		}
	}

	/**
	 * Write temporal date info for a dcat:Dataset
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param uri dataset URI
	 * @throws XMLStreamException
	 */
	private static void writeDates(XMLStreamWriter w, RepositoryConnection con, IRI uri)
		throws XMLStreamException {
		try (RepositoryResult<Statement> res = con.getStatements(uri, DCTERMS.TEMPORAL, null)) {
			while (res.hasNext()) {
				Value v = res.next().getObject();
				if (v instanceof IRI date) {
					w.writeStartElement("dct:temporal");
					w.writeStartElement("dct:PeriodOfTime");
					writeLiterals(w, con, date, DCAT.START_DATE, "dcat:startDate");
					writeLiterals(w, con, date, DCAT.END_DATE, "dcat:endDate");
					w.writeEndElement();
					w.writeEndElement();
				} else {
					LOG.error("Not a date IRI {}", v.stringValue());
				}
			}
		}
	}


	/**
	 * Write multiple contact points of a dcat:Dataset
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param uri URI of the dataset
	 * @param pred RDF predicate
	 * @throws XMLStreamException
	 */
	private static void writeContacts(XMLStreamWriter w, RepositoryConnection con,
		IRI uri, IRI pred) throws XMLStreamException {
		try (RepositoryResult<Statement> res = con.getStatements(uri, pred, null)) {
			while (res.hasNext()) {
				Value v = res.next().getObject();
				if (v instanceof IRI && con.hasStatement(null, null, (IRI) v, false)) {
					IRI contact = (IRI) v;
					w.writeStartElement("dcat:contactPoint");
					w.writeStartElement("vcard:Kind");
					
					if (con.hasStatement(contact, RDF.TYPE, VCARD4.INDIVIDUAL, false)) {
						writeType(w, con, contact, VCARD4.INDIVIDUAL);
					} else {
						writeType(w, con, contact, VCARD4.ORGANIZATION);
					}
					writeLiterals(w, con, contact, VCARD4.FN, "vcard:fn");				
					writeLiterals(w, con, contact, VCARD4.ORGANIZATION_NAME, "vcard:hasOrganizationName");
					writeLiterals(w, con, contact, VCARD4.HAS_ORGANIZATION_NAME, "vcard:hasOrganizationName");
					writeReferences(w, con, contact, VCARD4.HAS_URL, "vcard:hasURL");
					writeReferences(w, con, contact, VCARD4.HAS_EMAIL, "vcard:hasEmail");
					writeReferences(w, con, contact, VCARD4.HAS_TELEPHONE, "vcard:hasTelephone");
					w.writeEndElement();
					w.writeEndElement();
				} else {
					LOG.error("Not a contact IRI {}", v.stringValue());
				}
			}
		}
	}

	/**
	 * Write qualified roles of a dcat:Dataset
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param uri URI of the dataset
	 * @param pred RDF predicate
	 * @throws XMLStreamException
	 */
	private static void writeQualifiedAttribution(XMLStreamWriter w, RepositoryConnection con,
		IRI uri, IRI pred) throws XMLStreamException {
		try (RepositoryResult<Statement> res = con.getStatements(uri, pred, null)) {
			while (res.hasNext()) {
				w.writeStartElement("prov:qualifiedAttribution");
				w.writeStartElement("prov:Attribution");
				
				Resource attrib = (Resource) res.next().getObject();
				try (RepositoryResult<Statement> res2 = con.getStatements(attrib, PROV.AGENT_PROP, null)) {
					while(res2.hasNext()) {
						w.writeStartElement("prov:agent");		
						Resource agent = (Resource) res2.next().getObject();
						w.writeEmptyElement("prov:Agent");
						w.writeAttribute("rdf:about", agent.stringValue());
						w.writeEndElement();
					}
					writeReferences(w, con, attrib, DCAT.HAD_ROLE, "dcat:hadRole", "dcat:Role", false);
				}
				
				w.writeEndElement();
				w.writeEndElement();
			}
		}
	}

	/**
	 * Write qualified roles of a dcat:Dataset
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param uri URI of the dataset
	 * @param pred RDF predicate
	 * @throws XMLStreamException
	 */
	private static void writeUsedBy(XMLStreamWriter w, RepositoryConnection con, IRI uri, IRI pred) 
					throws XMLStreamException {
		try (RepositoryResult<Statement> res = con.getStatements(uri, pred, null)) {
			while (res.hasNext()) {
				w.writeStartElement("prov:wasUsedBy");
				w.writeStartElement("prov:Activity");
				
				Resource activity = (Resource) res.next().getObject();
				try (RepositoryResult<Statement> res2 = con.getStatements(activity, PROV.QUALIFIED_ASSOCIATION, null)) {
					while(res2.hasNext()) {
						w.writeStartElement("prov:qualifiedAssociation");		
						w.writeStartElement("prov:Association");

						Resource assoc = (Resource) res2.next().getObject();
						try (RepositoryResult<Statement> res3 = con.getStatements(assoc, PROV.HAD_PLAN, null)) {
							while(res3.hasNext()) {
								w.writeStartElement("prov:hadPlan");
								Resource plan = (Resource) res3.next().getObject();
								w.writeStartElement("prov:Plan");

								writeReferences(w, con, plan, PROV.WAS_DERIVED_FROM, "prov:wasDerivedFrom", false);
		
								w.writeEndElement();
								w.writeEndElement();
							}
						}

						w.writeEndElement();
						w.writeEndElement();
					}
				}

				writeReferences(w, con, activity, PROV.USED, "prov:used", false);

				try (RepositoryResult<Statement> res2 = con.getStatements(activity, PROV.GENERATED, null)) {
					while(res2.hasNext()) {
						w.writeStartElement("prov:generated");
						w.writeStartElement("prov:Entity");

						writeGenericInfo(w, con, (IRI) res2.next().getObject());

						w.writeEndElement();
						w.writeEndElement();
					}
				}
				
				w.writeEndElement();
				w.writeEndElement();
			}
		}
	}

	/**
	 * Write quality measurements of a Dataset, Distribution...
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param uri URI of the dataset / distribution
	 * @param pred RDF predicate
	 * @throws XMLStreamException
	 */
	private static void writeMeasurements(XMLStreamWriter w, RepositoryConnection con,
		IRI uri, IRI pred) throws XMLStreamException {
		try (RepositoryResult<Statement> res = con.getStatements(uri, pred, null)) {
			while (res.hasNext()) {
				w.writeStartElement("dqv:hasQualityMeasurement");
				w.writeStartElement("dqv:QualityMeasurement");

				Resource measurement = (Resource) res.next().getObject();
				writeLiterals(w, con, measurement, DQV.value, "dqv:value");
				writeReferences(w, con, measurement, DQV.isMeasurementOf, "dqv:isMeasurementOf");
				writeReferences(w, con, measurement, SDMX.UNIT_MEASURE, "sdmx:unitMeasure");

				w.writeEndElement();
				w.writeEndElement();
			}
		}
	}

	/**
	 * Write quality annotations of a Dataset, Distribution...
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param uri URI of the dataset / distribution
	 * @param pred RDF predicate
	 * @throws XMLStreamException
	 */
	private static void writeAnnotations(XMLStreamWriter w, RepositoryConnection con,
		IRI uri, IRI pred, String property, String wrapper) throws XMLStreamException {
		try (RepositoryResult<Statement> res = con.getStatements(uri, pred, null)) {
			while (res.hasNext()) {
				w.writeStartElement(property);
				w.writeStartElement(wrapper);

				Resource annotation = (Resource) res.next().getObject();
				try (RepositoryResult<Statement> res2 = con.getStatements(annotation, OA.hasBody, null)) {
					while (res2.hasNext()) {
						Resource body = (Resource) res2.next().getObject();
						w.writeStartElement("oa:hasBody");
						w.writeStartElement("oa:TextualBody");
						writeLiterals(w, con, body, RDF.VALUE, "rdf:value");
						writeReferences(w, con, body, DCTERMS.FORMAT, "dcterms:format");
						w.writeEndElement();
						w.writeEndElement();
					}
				}
				
				w.writeEndElement();
				w.writeEndElement();
			}
		}
	}

	/**
	 * Write bibliographic citation
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param cl class name (used for element tag)
	 * @param uri URI of the dataset
	 * @throws XMLStreamException
	 */
	private static void writeCited(XMLStreamWriter w, RepositoryConnection con, String cl, Resource uri) 
			throws XMLStreamException {
		w.writeStartElement(cl);
		writeLiterals(w, con, uri, DCTERMS.TITLE, "dct:title");	
		writeLiterals(w, con, uri, DCTERMS.IDENTIFIER, "dct:identifier");
		writeLiterals(w, con, uri, BIBO.doi, "bibo:doi");
		writeReferences(w, con, uri, BIBO.uri, "bibo:uri");
		w.writeEndElement();
	}

	/**
	 * Write funding
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param cl class name (used for element tag)
	 * @param uri URI of the dataset
	 * @throws XMLStreamException
	 */
	private static void writeFunding(XMLStreamWriter w, RepositoryConnection con, String cl, Resource uri) 
			throws XMLStreamException {
		w.writeStartElement(cl);
		writeLiterals(w, con, uri, FOAF.NAME, "foaf:name");
		w.writeEndElement();
	}

	/**
	 * Write geodcat roles of a dcat:Dataset
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param uri URI of the dataset
	 * @param pred RDF predicate
	 * @throws XMLStreamException
	 */
	private static void writeRole(XMLStreamWriter w, RepositoryConnection con,
		IRI uri, IRI pred, String el) throws XMLStreamException {
		try (RepositoryResult<Statement> res = con.getStatements(uri, pred, null)) {
			while (res.hasNext()) {
				Resource agent = (Resource) res.next().getObject();
				w.writeStartElement(el);
				w.writeEmptyElement("foaf:Agent");
				w.writeAttribute("rdf:about", agent.stringValue());
				w.writeEndElement();
			}
		}
	}
	
	/**
	 * Write multiple references
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param uri URI of the dataset
	 * @param pred RDF predicate
	 * @param el element name
	 * @throws XMLStreamException
	 */
	private static void writeSubjects(XMLStreamWriter w, RepositoryConnection con, Resource uri, IRI pred, 
			String el) throws XMLStreamException {
		try (RepositoryResult<Statement> res = con.getStatements(uri, pred, null)) {
			while (res.hasNext()) {
				Value val = res.next().getObject();
				if (val instanceof IRI iri) {
					w.writeEmptyElement(el);
					w.writeAttribute("rdf:resource", iri.stringValue());
				} else {
					if (val != null) {
						w.writeStartElement(el);
						w.writeCharacters(val.stringValue());
						w.writeEndElement();
					}
				}
			}
		}
	}

	/**
	 * Write RDF reference
	 *
	 * @param w XML writer
	 * @param el element name
	 * @param uri ID
	 * @param genid also write generated / skolem IRI
	 * @throws XMLStreamException
	 */
	private static void writeReference(XMLStreamWriter w, String el, Value uri, boolean genid) throws XMLStreamException {
		if (uri instanceof IRI iri) {
			if (genid || !uri.stringValue().contains(".genid")) {
				w.writeEmptyElement(el);
				w.writeAttribute("rdf:resource", iri.stringValue());
			} else {
				LOG.warn("Element {}: unexpected skolem URI {}, skipping", el, uri.stringValue());
			}
		} else {
			LOG.error("Element {}: not a reference IRI {}, skipping", el, uri.stringValue());
		}
	}

	/**
	 * Write multiple references
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param uri URI of the dataset
	 * @param pred RDF predicate
	 * @param el element name
	 * @param genid also write generated / skolem IRI
	 * @throws XMLStreamException
	 */
	private static void writeReferences(XMLStreamWriter w, RepositoryConnection con, Resource uri, IRI pred, 
			String el, boolean genid) throws XMLStreamException {
		try (RepositoryResult<Statement> res = con.getStatements(uri, pred, null)) {
			while (res.hasNext()) {
				writeReference(w, el, res.next().getObject(), genid);
			}
		}
	}

	/**
	 * Write multiple references, including generated / skolem IRI
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param uri URI of the dataset
	 * @param pred RDF predicate
	 * @param el element name
	 * @throws XMLStreamException
	 */
	private static void writeReferences(XMLStreamWriter w, RepositoryConnection con, Resource uri, IRI pred,
			String el) throws XMLStreamException {
		writeReferences(w, con, uri, pred, el, true);
	}

	/**
	 * Write references and their wrapper class
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param uri URI of the dataset
	 * @param pred RDF predicate
	 * @param el element name
	 * @param classWrap rdf wrapper class 
	 * @throws XMLStreamException
	 */
	private static void writeReferences(XMLStreamWriter w, RepositoryConnection con,
		Resource uri, IRI pred, String el, String classWrap, boolean concept) throws XMLStreamException {
		try (RepositoryResult<Statement> res = con.getStatements(uri, pred, null)) {
			while (res.hasNext()) {
				Value refUri = res.next().getObject();
				w.writeStartElement(el);

				if (refUri instanceof IRI iri) {
					String str = iri.stringValue();
					if( !str.contains(WELL_KNOWN)) {
						if(str.startsWith("http:") || str.startsWith("https:") || str.startsWith("ftp:") || 
								str.startsWith("mailto:") || str.startsWith("tel:")) {
							w.writeEmptyElement(classWrap);
							if (concept) {
								addSkosConcept(iri);
							}
							w.writeAttribute("rdf:about", str);
						} else {
							LOG.error("Not a valid IRI {}", str);
						}
					} else {
						if (classWrap.equals("foaf:Agent")) {
							w.writeEmptyElement("foaf:Agent");
							w.writeAttribute("rdf:resource", iri.stringValue());
						} else {
							w.writeStartElement(classWrap);
							writeGenericInfo(w, con, iri);
							w.writeEndElement();
						}
					}
				} else {
					LOG.error("Element {}: not a reference IRI {}, skipping", el, refUri.stringValue());
				}
				w.writeEndElement();
			}
		}
	}

	/**
	 * Write (additional) RDF type
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param uri URI of the dataset
	 * @param type RDF type
	 * @throws XMLStreamException
	 */
	private static void writeType(XMLStreamWriter w, RepositoryConnection con,  Resource iri, IRI type) 
		throws XMLStreamException {
		if (con.hasStatement(iri, RDF.TYPE, type, true)) {
			w.writeEmptyElement("rdf:type");
			w.writeAttribute("rdf:resource", type.stringValue());
		}
	}

	/**
	 * Write reference to dataservice or blank node to stub service
	 * 
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param uri URI of the dataset
	 * 
	 */
	private static void writeAccessService(XMLStreamWriter w, RepositoryConnection con,  Resource uri) 
			throws XMLStreamException {
		try (RepositoryResult<Statement> res = con.getStatements(uri, DCAT.ACCESS_SERVICE, null)) {
			while (res.hasNext()) {
				IRI service = (IRI) res.next().getObject();
				if (hasProperty(con, service, DCTERMS.IDENTIFIER)) {
					writeReferences(w, con, uri, DCAT.ACCESS_SERVICE, "dcat:accessService");					
				} else {
					// stub
					w.writeStartElement("dcat:accessService");
					w.writeStartElement("dcat:DataService");

					writeLiterals(w, con, service, DCTERMS.TITLE, "dct:title");
					writeReferences(w, con, service, DCAT.ENDPOINT_URL, "dcat:endpointURL");
					writeReferences(w, con, service, DCAT.ENDPOINT_DESCRIPTION, "dcat:endpointDescription");
					writeReferences(w, con, service, DCTERMS.CONFORMS_TO, "dct:conformsTo");
					writeReferences(w, con, service, GeoDCATAP.serviceProtocol, "geodcatap:serviceProtocol");

					w.writeEndElement();
					w.writeEndElement();
				}
			}
		}
	}
	
	/** 
	 * Write generic metadata
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param uri URI of the dataset
	 * @throws XMLStreamException
	 */
	private static void writeGeneric(XMLStreamWriter w, RepositoryConnection con, IRI uri) 
			throws XMLStreamException {
		writeReferences(w, con, uri, DCTERMS.LANGUAGE, "dct:language");
		writeLiterals(w, con, uri, DCTERMS.IDENTIFIER, "dct:identifier");

		writeLiterals(w, con, uri, DCTERMS.TITLE, "dct:title");
		writeLiterals(w, con, uri, DCTERMS.ALTERNATIVE, "dct:alternative");
		writeLiterals(w, con, uri, DCTERMS.DESCRIPTION, "dct:description");
		writeLiterals(w, con, uri, DCTERMS.ABSTRACT, "dct:abstract");
		writeReferences(w, con, uri, DCTERMS.TYPE, "dct:type");
		
		writeLiterals(w, con, uri, DCTERMS.CREATED, "dct:created");
		writeLiterals(w, con, uri, DCTERMS.ISSUED, "dct:issued");
		writeLiterals(w, con, uri, DCTERMS.MODIFIED, "dct:modified");

		writeReferences(w, con, uri, ADMS.identifier, "adms:identifier", "adms:Identifier", false);
		writeReferences(w, con, uri, ADMS.status, "adms:status");
		writeReferences(w, con, uri, ADMS.representationTechnique, "adms:representationTechnique");

		writeLiterals(w, con, uri, ADMS.versionNotes, "adms:versionNotes");		
		writeLiterals(w, con, uri, DCAT.VERSION, "dcat:version");
		writeReferences(w, con, uri, DCTERMS.HAS_VERSION, "dct:hasVersion");
		
		writeLiterals(w, con, uri, DCTERMS.RELATION, "dct:relation");
		writeLiterals(w, con, uri, DCTERMS.SOURCE, "dct:source");
		writeLiterals(w, con, uri, DCTERMS.REFERENCES, "dct:references");
		writeLiterals(w, con, uri, DCTERMS.IS_REFERENCED_BY, "dct:isReferencedBy");

		writeReferences(w, con, uri, DCTERMS.PUBLISHER, "dct:publisher");
		writeReferences(w, con, uri, DCTERMS.CREATOR, "dct:creator");
		writeReferences(w, con, uri, DCTERMS.CONTRIBUTOR, "dct:contributor");
		writeReferences(w, con, uri, DCTERMS.RIGHTS_HOLDER, "dct:rightsHolder");

		writeReferences(w, con, uri, DCTERMS.CONFORMS_TO, "dct:conformsTo");
		writeReferences(w, con, uri, DCTERMS.ACCESS_RIGHTS, "dct:accessRights");
		writeReferences(w, con, uri, DCATAPHVD.applicableLegislation, "dcatap:applicableLegislation");
		writeReferences(w, con, uri, DCATAPHVD.hvdCategory, "dcatap:hvdCategory");

		writeReferences(w, con, uri, DCTERMS.RIGHTS, "dct:rights");

		writeLiterals(w, con, uri, DCAT.TEMPORAL_RESOLUTION, "dcat:temporalResolution");
		
		writeLiterals(w, con, uri, DCAT.SPATIAL_RESOLUTION_IN_METERS, "dcat:spatialResolutionInMeters");
		writeLiterals(w, con, uri, GeoDCATAP.spatialResolutionAsText, "geodcatap:spatialResolutionAsText");
		writeReferences(w, con, uri, GeoDCATAP.referenceSystem, "geodcatap:referenceSystem");

		writeMeasurements(w, con, uri, DQV.hasQualityMeasurement);
	}

	/**
	 * Write dcat distribution
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param uri URI of the dataset
	 * @throws XMLStreamException
	 */
	private static void writeDist(XMLStreamWriter w, RepositoryConnection con,
		IRI uri) throws XMLStreamException {
		w.writeStartElement("dcat:Distribution");
		w.writeAttribute("rdf:about", uri.stringValue());

		writeGeneric(w, con, uri);

		writeReferences(w, con, uri, FOAF.PAGE, "foaf:page", "foaf:Document", false);
		writeReferences(w, con, uri, DCAT.MEDIA_TYPE, "dcat:mediaType");
		writeReferences(w, con, uri, DCTERMS.FORMAT, "dct:format");
		writeReferences(w, con, uri, DCAT.COMPRESS_FORMAT, "dcat:compressFormat");
		writeReferences(w, con, uri, DCAT.PACKAGE_FORMAT, "dcat:packageFormat");

		writeReferences(w, con, uri, DCAT.ACCESS_URL, "dcat:accessURL");
		writeReferences(w, con, uri, DCAT.DOWNLOAD_URL, "dcat:downloadURL");

		writeAccessService(w, con, uri); 
		
		writeReferences(w, con, uri, DCTERMS.LICENSE, "dct:license");

		writeReferences(w, con, uri, DCATAP.AVAILABILITY, "dcatap:availability");
		writeLiterals(w, con, uri, DCAT.BYTE_SIZE, "dcat:byteSize");
		writeLiterals(w, con, uri, CONTENT.CHARACTER_ENCODING, "cnt:characterEncoding");
	
		writeReferences(w, con, uri, MobilityDCATAP.applicationLayerProtocol, "mobilitydcatap:applicationLayerProtocol");
		writeReferences(w, con, uri, MobilityDCATAP.communicationMethod, "mobilitydcatap:communicationMethod");
		writeReferences(w, con, uri, MobilityDCATAP.grammar, "mobilitydcatap:grammar");
		writeReferences(w, con, uri, MobilityDCATAP.mobilityDataStandard, "mobilitydcatap:mobilityDataStandard");
		writeLiterals(w, con, uri, MobilityDCATAP.dataFormatNotes, "mobilitydcatap:dataFormatNotes");
		
		w.writeEndElement();
	}

	/**
	 * Write DCAT Dataset / Dataservice / Series
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param cl class name (used for element tag)
	 * @param uri URI of the dataset
	 * @throws XMLStreamException
	 */
	private static void writeResource(XMLStreamWriter w, RepositoryConnection con, String cl, IRI uri) 
			throws XMLStreamException {
		w.writeStartElement(cl);
		w.writeAttribute("rdf:about", uri.toString());

		writeGeneric(w, con, uri);

		writeLiterals(w, con, uri, DCAT.KEYWORD, "dcat:keyword");
		writeSubjects(w, con, uri, DCTERMS.SUBJECT, "dct:subject");
		writeReferences(w, con, uri, DCAT.THEME, "dcat:theme");
		writeReferences(w, con, uri, DCAT.LANDING_PAGE, "dcat:landingPage", "foaf:Document", false);
		writeReferences(w, con, uri, FOAF.PAGE, "foaf:page", "foaf:Document", false);

		if (cl.equals("dcat:DataService")) {
			writeReferences(w, con, uri, DCAT.ENDPOINT_URL, "dcat:endpointURL");
			writeReferences(w, con, uri, DCAT.ENDPOINT_DESCRIPTION, "dcat:endpointDescription");
			writeReferences(w, con, uri, DCAT.SERVES_DATASET, "dcat:servesDataset");
		}

		writeReferences(w, con, uri, DCAT.IN_SERIES, "dcat:inSeries");
		
		// samples (geo-dcat-ap)
		try (RepositoryResult<Statement> res = con.getStatements(uri, ADMS.sample, null)) {
			while (res.hasNext()) {
				w.writeStartElement("adms:sample");
				writeDist(w, con, (IRI) res.next().getObject());
				w.writeEndElement();
			}
		}
		// citations
		writeLiterals(w, con, uri, DCTERMS.BIBLIOGRAPHIC_CITATION, "dct:bibliographicCitation");
		try (RepositoryResult<Statement> res = con.getStatements(uri, BIBO.citedBy, null)) {
			while (res.hasNext()) {
				w.writeStartElement("bibo:citedBy");
				writeCited(w, con, "bibo:Document", (Resource) res.next().getObject());
				w.writeEndElement();
			}
		}
		writeLiterals(w, con, uri, CiteDCATAP.isCompiledBy, "citedcat:isCompiledBy");
		writeLiterals(w, con, uri, CiteDCATAP.compiles, "citedcat:compiles");
	
		// funding
		try (RepositoryResult<Statement> res = con.getStatements(uri, CiteDCATAP.isFundedBy, null)) {
			while (res.hasNext()) {
				Statement stmt = res.next();
				if (stmt.getObject() instanceof Resource resource) {
					w.writeStartElement("citedcat:isFundedBy");
					writeFunding(w, con, "foaf:Project", resource);
					w.writeEndElement();
				} else {
					LOG.error("Not a funding resource, removing {}", stmt);
				}
			}
		}

		writeContacts(w, con, uri, DCAT.CONTACT_POINT);

		writeReferences(w, con, uri, DCTERMS.SPATIAL, "dct:spatial");
		writeReferences(w, con, uri, DCTERMS.ACCRUAL_PERIODICITY, "dct:accrualPeriodicity");
		writeReferences(w, con, uri, DCTERMS.PROVENANCE, "dct:provenance");
		writeQualifiedAttribution(w, con, uri, PROV.QUALIFIED_ATTRIBUTION);
		writeUsedBy(w, con, uri, PROV.WAS_USED_BY);

		writeDates(w, con, uri);

		writeLiterals(w, con, uri, GeoDCATAP.purpose, "geodcatap:purpose");
	
		writeReferences(w, con, uri, GeoDCATAP.referenceSystem, "geodcatap:referenceSystem");
		writeReferences(w, con, uri, GeoDCATAP.resourceType, "geodcatap:resourceType");
		writeReferences(w, con, uri, GeoDCATAP.topicCategory, "geodcatap:topicCategory");
		
		if (cl.equals("dcat:DataService")) {
			writeReferences(w, con, uri, DCTERMS.LICENSE, "dct:license");
			writeReferences(w, con, uri, GeoDCATAP.serviceCategory, "geodcatap:serviceCategory");
			writeReferences(w, con, uri, GeoDCATAP.serviceProtocol, "geodcatap:serviceProtocol");
			writeReferences(w, con, uri, GeoDCATAP.serviceType, "geodcatap:serviceType");
		}
		
		writeRole(w, con, uri, GeoDCATAP.custodian, "geodcatap:custodian");
		writeRole(w, con, uri, GeoDCATAP.distributor, "geodcatap:distributor");
		writeRole(w, con, uri, GeoDCATAP.originator, "geodcatap:originator");
		writeRole(w, con, uri, GeoDCATAP.processor, "geodcatap:processor");
		writeRole(w, con, uri, GeoDCATAP.resourceProvider, "geodcatap:resourceProvider");

		writeAnnotations(w, con, uri, DQV.hasQualityAnnotation, "dqv:qualityAnnotation", "dqv:QualityAnnotation");

		writeAnnotations(w, con, uri, MobilityDCATAP.assessmentResult, "mobilitydcatap:assessmentResult", "mobilitydcatap:Assessment");
		
		writeReferences(w, con, uri, MobilityDCATAP.georeferencingMethod, "mobilitydcatap:georeferencingMethod");
		writeReferences(w, con, uri, MobilityDCATAP.mobilityTheme, "mobilitydcatap:mobilityTheme");
		writeReferences(w, con, uri, MobilityDCATAP.networkCoverage, "mobilitydcatap:networkCoverage");
		writeReferences(w, con, uri, MobilityDCATAP.transportMode, "mobilitydcatap:transportMode");

		// full distributions
		try (RepositoryResult<Statement> res = con.getStatements(uri, DCAT.HAS_DISTRIBUTION, null)) {
			while (res.hasNext()) {
				w.writeStartElement("dcat:distribution");
				writeDist(w, con, (IRI) res.next().getObject());
				w.writeEndElement();
			}
		}

		w.writeEndElement();
	}

	/**
	 * Check if dataset or dataservice has a property
	 * 
	 * @param con RDF triple store connection
	 * @param iri
	 * @pram prop
	 * @return true or false
	 */
	private static boolean hasProperty(RepositoryConnection con, IRI iri, IRI prop) {
		return con.hasStatement(iri, prop, null, false);	
	}

	/**
	 * Check uniqueness of dct:identifier
	 * 
	 * @param con
	 * @param iri
	 * @return 
	 */
	private static boolean isUnique(RepositoryConnection con, IRI iri) {
		try (RepositoryResult<Statement> res = con.getStatements(iri, DCTERMS.IDENTIFIER, null)) {
			while (res.hasNext()) {
				String id = res.next().getObject().stringValue();
				if (id.isBlank()) {
					LOG.warn("Empty dct:identifier for {}", iri);
				} else {
					if (!IDENTIFIERS.add(id)) {
						LOG.error("{} ID {} already present, skipping ...", iri, id);
						return false;
					}
				}
			}
		}
		return true;
	}

	/**
	 * Write DCAT dataset / service / series
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param type RDF type
	 * @param cl RDF class as string
	 * @param prop wrapper property
	 * @throws XMLStreamException
	 */
	private static void writeResources(XMLStreamWriter w, RepositoryConnection con, IRI type, String cl, String prop)
		throws XMLStreamException {
		int nr = 0;
		int duplicates = 0;
		int incomplete = 0;

		try (RepositoryResult<Statement> res = con.getStatements(null, RDF.TYPE, type)) {
			while (res.hasNext()) {
				IRI subj = (IRI) res.next().getSubject();
				if (!hasProperty(con, subj, DCTERMS.IDENTIFIER)) {
					LOG.warn("Incomplete, not identifier for {}, skipping", subj);
					incomplete++;
					continue;
				}
				if (!isUnique(con, subj)) {
					LOG.warn("Duplicate {}, skipping", subj);
					duplicates++;
					continue;
				}
				if (!hasProperty(con, subj, DCTERMS.TITLE)) {
					LOG.warn("No title for {}, skipping", subj);
					incomplete++;
					continue;
				}
				nr++;
				if (prop != null) {
					w.writeStartElement(prop);
					writeResource(w, con, cl, subj);
					w.writeEndElement();
				} else {
					writeResource(w, con, cl, subj);
				}
			}
		}
		LOG.info("Wrote {} {}, {} duplicates, {} incompletes", nr, cl, duplicates, incomplete);
	}

	/**
	 * Write multiple file formats
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param uri URI of the dataset
	 * @param pred RDF predicate
	 * @throws XMLStreamException
	 */
	private static void writeConcepts(XMLStreamWriter w, RepositoryConnection con, IRI pred, String classWrap) 
			throws XMLStreamException {
		
		Set<IRI> concepts;
	
		try (RepositoryResult<Statement> res = con.getStatements(null, pred, null)) {
			concepts = res.stream()
							.map(Statement::getObject)
							.filter(IRI.class::isInstance)
							.map(IRI.class::cast)
							.filter(i -> i.toString().startsWith("http"))
							.filter(i -> con.hasStatement(null, null, i, false))
							.collect(Collectors.toSet());
		}

		if (concepts == null || concepts.isEmpty()) {
			return;
		}
		for (IRI concept: concepts) {
			w.writeStartElement(classWrap);
			w.writeAttribute("rdf:about", concept.toString());
			if(! classWrap.equals("skos:Concept")) {
				w.writeEmptyElement("rdf:type");
				w.writeAttribute("rdf:resource", SKOS.CONCEPT.stringValue());
			}
			writeLiterals(w, con, concept, SKOS.PREF_LABEL, "skos:prefLabel");
			writeReferences(w, con, concept, SKOS.IN_SCHEME, "skos:inScheme");
			w.writeEndElement();
		}
		LOG.info("Wrote {} {} concepts", concepts.size(), classWrap);
		
	}

	/**
	 * Write document (license, standard...) info
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @throws XMLStreamException
	 */
	private static void writeDocuments(XMLStreamWriter w, RepositoryConnection con, IRI pred, String classWrap) throws XMLStreamException {

		Set<IRI> documents;
	
		try (RepositoryResult<Statement> res = con.getStatements(null, pred, null)) {
			documents = res.stream()
							.map(Statement::getObject)
							.filter(IRI.class::isInstance)
							.map(IRI.class::cast)
							.filter(i -> i.toString().startsWith("http"))
							.filter(i -> con.hasStatement(null, null, i, false))
							.collect(Collectors.toSet());		
		}

		if (documents == null || documents.isEmpty()) {
			return;
		}

		for (IRI document: documents) {
			w.writeStartElement(classWrap);
			w.writeAttribute("rdf:about", document.toString());
			writeGenericInfo(w, con, document);
			w.writeEndElement();
		}
		LOG.info("Wrote {} {} documents", documents.size(), classWrap);
	}

	/**
	 * Write location info
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @throws XMLStreamException
	 */
	private static void writeLocations(XMLStreamWriter w, RepositoryConnection con) throws XMLStreamException {
		int nr = 0;

		try (RepositoryResult<Statement> res = con.getStatements(null, RDF.TYPE, DCTERMS.LOCATION)) {
			while (res.hasNext()) {
				IRI location = (IRI) res.next().getSubject();
				if (con.hasStatement(null, null, location, false)) {
					Value bbox = null;
					try(RepositoryResult<Statement> bboxes = con.getStatements(location, DCAT.BBOX, null)) {
						while (bboxes.hasNext()) {
							Value val  = bboxes.next().getObject();
							if (val.stringValue().startsWith("POLYGON")) {
								bbox = val;
							}
						}
					}
					if (bbox != null) {
						nr++;
						w.writeStartElement("dct:Location");
						w.writeAttribute("rdf:about", location.toString());
						writeLiterals(w, con, location, SKOS.PREF_LABEL, "skos:prefLabel");
						writeLiteralOrReference(w, "dcat:bbox", bbox);
						writeLiterals(w, con, location, DCAT.CENTROID, "dcat:centroid");
						writeReferences(w, con, location, SKOS.IN_SCHEME, "skos:inScheme");
						w.writeEndElement();
					}
				}
			}
		}
		LOG.info("Wrote {} locations", nr);
	}

	/**
	 * Write FOAF organization
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param iri iRI of the organization
	 * @throws XMLStreamException
	 */
	private static void writeAgent(XMLStreamWriter w, RepositoryConnection con, Resource iri) 
			throws XMLStreamException {
		w.writeStartElement("foaf:Agent");
		w.writeAttribute("rdf:about", iri.stringValue());
	
		if (con.hasStatement(iri, RDF.TYPE, FOAF.PERSON, false)) {
			writeType(w, con, iri, FOAF.PERSON);
			writeLiterals(w, con, iri, FOAF.NAME, "foaf:name");
			writeLiterals(w, con, iri, FOAF.GIVEN_NAME, "foaf:givenName");
			writeLiterals(w, con, iri, FOAF.FAMILY_NAME, "foaf:familyName");
			writeReferences(w, con, iri, FOAF.WORKPLACE_HOMEPAGE, "foaf:workPlaceHomepage", "foaf:Document", false);
			// mainly ORCID for researchers
			writeLiterals(w, con, iri, DCTERMS.IDENTIFIER, "dct:identifier");
		} else {
			writeType(w, con, iri, FOAF.ORGANIZATION);
			writeReferences(w, con, iri, DCTERMS.TYPE, "dct:type");
			writeLiterals(w, con, iri, FOAF.NAME, "foaf:name");
			writeReferences(w, con, iri, FOAF.HOMEPAGE, "foaf:homepage", "foaf:Document", false);
		}

		writeReferences(w, con, iri, ORG.MEMBER_OF, "org:memberOf");
		writeReferences(w, con, iri, FOAF.MBOX, "foaf:mbox");
		writeReferences(w, con, iri, FOAF.PHONE, "foaf:phone");
		w.writeEndElement();
	}

	/**
	 * Write FOAF organizations
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @throws XMLStreamException
	 */
	private static void writeAgents(XMLStreamWriter w, RepositoryConnection con)
		throws XMLStreamException {
		int nr = 0;

		try (RepositoryResult<Statement> res = con.getStatements(null, RDF.TYPE, FOAF.AGENT)) {
			while (res.hasNext()) {
				IRI agent = (IRI) res.next().getSubject();
				if (con.hasStatement(null, null, agent, false)) {
					nr++;
					writeAgent(w, con, agent);
				}
			}
		}
		LOG.info("Wrote {} organizations", nr);
	}

	
	/**
	 * Write DCAT catalog to XML.
	 *
	 * @param w XML writer
	 * @param con RDF triple store connection
	 * @param catalog uri of the catalog
	 */
	private static void writeCatalog(XMLStreamWriter w, RepositoryConnection con, String catalog)
		throws XMLStreamException {

		w.writeStartElement("rdf:RDF");
		writePrefixes(w);

		w.writeStartElement("dcat:Catalog");
		w.writeAttribute("rdf:about", catalog);

		IRI uri = con.getValueFactory().createIRI(catalog);
		writeGeneric(w, con, uri);
		writeReferences(w, con, uri, FOAF.HOMEPAGE, "foaf:homepage");
		writeReferences(w, con, uri, DCTERMS.LICENSE, "dct:license");
		writeResources(w, con, DCAT.DATASET, "dcat:Dataset", "dcat:dataset");
		writeResources(w, con, DCAT.DATA_SERVICE, "dcat:DataService", "dcat:service");

		w.writeEndElement();

		writeResources(w,con, DCAT.DATASET_SERIES, "dcat:DatasetSeries", null); // there's no dcat:datasetseries property in a catalog
	
		writeAgents(w, con);

		writeLocations(w, con);
	
		writeDocuments(w, con, FOAF.PAGE, "foaf:Document");
		writeDocuments(w, con, DCATAPHVD.applicableLegislation, "eli:LegalResource");
		writeDocuments(w, con, DCTERMS.PROVENANCE, "dct:ProvenanceStatement");
		writeDocuments(w, con, DCTERMS.LICENSE, "dct:LicenseDocument");
		writeDocuments(w, con, DCTERMS.CONFORMS_TO, "dct:Standard");
		writeDocuments(w, con, DCTERMS.RIGHTS, "dct:RightsStatement");
		
		writeConcepts(w, con, DCTERMS.ACCESS_RIGHTS, "dct:RightsStatement");
		writeConcepts(w, con, DCTERMS.ACCRUAL_PERIODICITY, "dct:Frequency");
		writeConcepts(w, con, DCTERMS.LANGUAGE, "dct:LinguisticSystem");
		writeConcepts(w, con, DCTERMS.FORMAT, "dct:MediaTypeOrExtent");
		writeConcepts(w, con, DCTERMS.TYPE, "skos:Concept");
		writeConcepts(w, con, DCAT.MEDIA_TYPE, "dct:MediaType");
		writeConcepts(w, con, DCAT.COMPRESS_FORMAT, "dct:MediaType");
		writeConcepts(w, con, DCAT.THEME, "skos:Concept");
		writeConcepts(w, con, DCTERMS.SUBJECT, "skos:Concept");		
		writeConcepts(w, con, DCATAPHVD.hvdCategory, "skos:Concept");
		writeConcepts(w, con, GeoDCATAP.topicCategory, "skos:Concept");
		writeConcepts(w, con, MobilityDCATAP.mobilityTheme, "skos:Concept");

		w.writeEndElement();
	}

	/**
	 * Return indenting XML serializer
	 *
	 * @return Saxon serializer
	 */
	private static Serializer getSerializer() {
		Configuration config = new Configuration();
		Processor processor = new Processor(config);
		Serializer s = processor.newSerializer();
		s.setOutputProperty(Property.METHOD, "xml");
		s.setOutputProperty(Property.ENCODING, "utf-8");
		s.setOutputProperty(Property.INDENT, "yes");
		s.setOutputProperty(Property.ESCAPE_URI_ATTRIBUTES, "yes");
		return s;
	}

	/**
	 * Check circular references (object same as subject)
	 * @param con 
	 */
	private static void checkCircular(RepositoryConnection con) {
		int circulars = 0;
		
		try(RepositoryResult<Statement> res = con.getStatements(null, RDF.TYPE, null)) {
			while(res.hasNext()) {
				Resource subj = res.next().getSubject();
				try(RepositoryResult<Statement> res2 = con.getStatements(subj, null, subj)) {
					while(res2.hasNext()) {
						Resource obj = res2.next().getPredicate();
						LOG.warn("Circular reference {} {}", subj, obj);
						circulars++;
					}
				}
			}
		}
		LOG.info("Detected {} circulars", circulars);
	}

	private static boolean isValidIRI(IRI iri) {
		String str = iri.stringValue();
		if (str.startsWith("https://") || str.startsWith("http://") || str.startsWith("ftp://")) {
			return str.contains(".") && !str.contains(" ") && str.length() > 10;
		}
		
		if (str.startsWith("mailto:")) {
			return str.contains("@") && str.contains(".") && !str.contains(" ") && str.length() > 13;
		}
		
		if (str.startsWith("tel:")) {
			return str.length() > 5;
		}
		return false;
	}

	/**
	 * Check if syntax of URLs / mailto IRI are valid, remove the statement if this isn't the case
	 * 
	 * @param con 
	 * @throws URISyntaxException
	 */
	private static void checkAllIRIs(RepositoryConnection con) {
		int invalid = 0;
		
		try(RepositoryResult<Statement> res = con.getStatements(null, null, null)) {
			while(res.hasNext()) {
				Statement stmt = res.next();
				Resource subjRes = stmt.getSubject();
				boolean remove = false;
				if (subjRes instanceof IRI iri && !isValidIRI(iri)) {
					LOG.error("Invalid or relative subject IRI {}, removing ", stmt);
					remove = true;
				}
				
				Value objRes = stmt.getObject();
				if (objRes instanceof IRI iri && !isValidIRI(iri)) {
					LOG.error("Invalid or relative object IRI {}, removing", stmt);
					remove = true;
				}
				if (remove) {
					invalid++;
					con.remove(stmt);
				}
			}
		}
		LOG.info("Detected {} invalid IRIs", invalid);
	}

	/**
	 * Main program
	 *
	 * @param args
	 */
	public static void main(String[] args) {
		LOG.info("-- START --");
		if (args.length < 2) {
			LOG.error("No input or output file");
			System.exit(-1);
		}

		Optional<RDFFormat> fmtin = Rio.getParserFormatForFileName(args[0]);
		if (!fmtin.isPresent()) {
			LOG.error("No parser for input {}", args[0]);
			System.exit(-2);
		}

		Repository repo = new SailRepository(new MemoryStore());

		Serializer s = getSerializer();
		s.setOutputFile(new File(args[1]));

		String catalog = "http://data.gov.be/catalog";
		if (args.length > 2) {
			catalog = args[2];
		}

		try (RepositoryConnection con = repo.getConnection()) {
			ParserConfig cfg = new ParserConfig();
			cfg.set(BasicParserSettings.VERIFY_URI_SYNTAX, true);
			cfg.set(BasicParserSettings.VERIFY_RELATIVE_URIS, true);
			cfg.set(NTriplesParserSettings.FAIL_ON_INVALID_LINES, true);
	
			con.setParserConfig(cfg);
			con.add(new File(args[0]), BASE_URI, fmtin.get());
			
			checkCircular(con);
			
			checkAllIRIs(con);

			XMLStreamWriter w = s.getXMLStreamWriter();

			w.writeStartDocument();
			writeCatalog(w, con, catalog);
			w.writeEndDocument();

			w.close();
		} catch (IOException | XMLStreamException | SaxonApiException ex) {
			LOG.error("Error converting", ex);
			System.exit(-1);
		} finally {
			repo.shutDown();
		}
		
		// verify once more

		RDFParser parser = Rio.createParser(RDFFormat.RDFXML);
		ParserConfig cfg = new ParserConfig();
		cfg.set(BasicParserSettings.VERIFY_URI_SYNTAX, true);
		cfg.set(BasicParserSettings.VERIFY_RELATIVE_URIS, true);
		cfg.set(XMLParserSettings.FAIL_ON_INVALID_QNAME, true);
		cfg.set(XMLParserSettings.FAIL_ON_MISMATCHED_TAGS, true);
		cfg.set(XMLParserSettings.FAIL_ON_NON_STANDARD_ATTRIBUTES, true);
		cfg.set(XMLParserSettings.FAIL_ON_SAX_NON_FATAL_ERRORS, true);
		parser.setParserConfig(cfg);
		parser.setValueFactory(new ValidatingValueFactory());

		try(Reader r = Files.newBufferedReader(Paths.get(args[1]))) {
			parser.parse(r, BASE_URI);
		} catch (Exception ex) {
			LOG.error("Error validating", ex);
			System.exit(-2);
		}
		LOG.info("-- END --");
	}
}
