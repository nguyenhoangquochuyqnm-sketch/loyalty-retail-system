import React, { useEffect, useState } from 'react';
import { Button, Table } from 'react-bootstrap';
import { Translate, getSortState } from 'react-jhipster';
import { Link, useLocation, useNavigate } from 'react-router';

import { faSort, faSortDown, faSortUp } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import { overrideSortStateWithQueryParams } from 'app/shared/util/entity-utils';
import { ASC, DESC } from 'app/shared/util/pagination.constants';

import { getEntities } from './invoice-item.reducer';

export const InvoiceItem = () => {
  const dispatch = useAppDispatch();

  const pageLocation = useLocation();
  const navigate = useNavigate();

  const [sortState, setSortState] = useState(overrideSortStateWithQueryParams(getSortState(pageLocation, 'id'), pageLocation.search));

  const invoiceItemList = useAppSelector(state => state.invoiceItem.entities);
  const loading = useAppSelector(state => state.invoiceItem.loading);

  const getAllEntities = () => {
    dispatch(
      getEntities({
        sort: `${sortState.sort},${sortState.order}`,
      }),
    );
  };

  const sortEntities = () => {
    getAllEntities();
    const endURL = `?sort=${sortState.sort},${sortState.order}`;
    if (pageLocation.search !== endURL) {
      navigate(`${pageLocation.pathname}${endURL}`);
    }
  };

  useEffect(() => {
    sortEntities();
  }, [sortState.order, sortState.sort]);

  const sort = p => () => {
    setSortState({
      ...sortState,
      order: sortState.order === ASC ? DESC : ASC,
      sort: p,
    });
  };

  const handleSyncList = () => {
    sortEntities();
  };

  const getSortIconByFieldName = (fieldName: string) => {
    const sortFieldName = sortState.sort;
    const { order } = sortState;
    if (sortFieldName !== fieldName) {
      return faSort;
    }
    return order === ASC ? faSortUp : faSortDown;
  };

  return (
    <div>
      <h2 id="invoice-item-heading" data-cy="InvoiceItemHeading">
        <Translate contentKey="loyaltySystemApp.invoiceItem.home.title">Invoice Items</Translate>
        <div className="d-flex justify-content-end">
          <Button className="me-2" variant="info" onClick={handleSyncList} disabled={loading}>
            <FontAwesomeIcon icon="sync" spin={loading} />{' '}
            <Translate contentKey="loyaltySystemApp.invoiceItem.home.refreshListLabel">Refresh List</Translate>
          </Button>
          <Link to="/invoice-item/new" className="btn btn-primary jh-create-entity" id="jh-create-entity" data-cy="entityCreateButton">
            <FontAwesomeIcon icon="plus" />
            &nbsp;
            <Translate contentKey="loyaltySystemApp.invoiceItem.home.createLabel">Create new Invoice Item</Translate>
          </Link>
        </div>
      </h2>
      <div className="table-responsive">
        {invoiceItemList?.length > 0 ? (
          <Table responsive>
            <thead>
              <tr>
                <th className="hand" onClick={sort('id')}>
                  <Translate contentKey="loyaltySystemApp.invoiceItem.id">ID</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('id')} />
                </th>
                <th className="hand" onClick={sort('productName')}>
                  <Translate contentKey="loyaltySystemApp.invoiceItem.productName">Product Name</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('productName')} />
                </th>
                <th className="hand" onClick={sort('categoryName')}>
                  <Translate contentKey="loyaltySystemApp.invoiceItem.categoryName">Category Name</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('categoryName')} />
                </th>
                <th className="hand" onClick={sort('unitPrice')}>
                  <Translate contentKey="loyaltySystemApp.invoiceItem.unitPrice">Unit Price</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('unitPrice')} />
                </th>
                <th className="hand" onClick={sort('quantity')}>
                  <Translate contentKey="loyaltySystemApp.invoiceItem.quantity">Quantity</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('quantity')} />
                </th>
                <th className="hand" onClick={sort('lineTotal')}>
                  <Translate contentKey="loyaltySystemApp.invoiceItem.lineTotal">Line Total</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('lineTotal')} />
                </th>
                <th>
                  <Translate contentKey="loyaltySystemApp.invoiceItem.invoice">Invoice</Translate> <FontAwesomeIcon icon="sort" />
                </th>
                <th>
                  <Translate contentKey="loyaltySystemApp.invoiceItem.product">Product</Translate> <FontAwesomeIcon icon="sort" />
                </th>
                <th />
              </tr>
            </thead>
            <tbody>
              {invoiceItemList.map(invoiceItem => (
                <tr key={`entity-${invoiceItem.id}`} data-cy="entityTable">
                  <td>
                    <Button as={Link as any} to={`/invoice-item/${invoiceItem.id}`} variant="link" size="sm">
                      {invoiceItem.id}
                    </Button>
                  </td>
                  <td>{invoiceItem.productName}</td>
                  <td>{invoiceItem.categoryName}</td>
                  <td>{invoiceItem.unitPrice}</td>
                  <td>{invoiceItem.quantity}</td>
                  <td>{invoiceItem.lineTotal}</td>
                  <td>
                    {invoiceItem.invoice ? <Link to={`/invoice/${invoiceItem.invoice.id}`}>{invoiceItem.invoice.invoiceNo}</Link> : ''}
                  </td>
                  <td>{invoiceItem.product ? <Link to={`/product/${invoiceItem.product.id}`}>{invoiceItem.product.code}</Link> : ''}</td>
                  <td className="text-end">
                    <div className="btn-group flex-btn-group-container">
                      <Button
                        as={Link as any}
                        to={`/invoice-item/${invoiceItem.id}`}
                        variant="info"
                        size="sm"
                        data-cy="entityDetailsButton"
                      >
                        <FontAwesomeIcon icon="eye" />{' '}
                        <span className="d-none d-md-inline">
                          <Translate contentKey="entity.action.view">View</Translate>
                        </span>
                      </Button>
                      <Button
                        as={Link as any}
                        to={`/invoice-item/${invoiceItem.id}/edit`}
                        variant="primary"
                        size="sm"
                        data-cy="entityEditButton"
                      >
                        <FontAwesomeIcon icon="pencil-alt" />{' '}
                        <span className="d-none d-md-inline">
                          <Translate contentKey="entity.action.edit">Edit</Translate>
                        </span>
                      </Button>
                      <Button
                        onClick={() => (globalThis.location.href = `/invoice-item/${invoiceItem.id}/delete`)}
                        variant="danger"
                        size="sm"
                        data-cy="entityDeleteButton"
                      >
                        <FontAwesomeIcon icon="trash" />{' '}
                        <span className="d-none d-md-inline">
                          <Translate contentKey="entity.action.delete">Delete</Translate>
                        </span>
                      </Button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </Table>
        ) : (
          !loading && (
            <div className="alert alert-warning">
              <Translate contentKey="loyaltySystemApp.invoiceItem.home.notFound">No Invoice Items found</Translate>
            </div>
          )
        )}
      </div>
    </div>
  );
};

export default InvoiceItem;
